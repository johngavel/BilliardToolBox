/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.storage;

import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Atomic UTF-8 JSON file store preserving {@code *.bak} recovery files and strict schema versioning
 * across all local Billiard ToolBox repositories.
 */
public final class JsonStore {

  private static final Logger LOGGER = Logger.getLogger(JsonStore.class.getName());

  private final Gson gson;

  /** Creates a JsonStore configured with UTC {@link Instant} and {@link LocalDate} adapters. */
  public JsonStore() {
    this.gson = buildGson();
  }

  /**
   * Builds the shared Gson instance used by storage and export services.
   *
   * @return configured Gson
   */
  public static Gson buildGson() {
    JsonSerializer<Instant> instantSer =
        (src, type, ctx) -> src == null ? null : new JsonPrimitive(src.toString());
    JsonDeserializer<Instant> instantDeser = (json, type, ctx) -> Instant.parse(json.getAsString());
    JsonSerializer<LocalDate> dateSer =
        (src, type, ctx) -> src == null ? null : new JsonPrimitive(src.toString());
    JsonDeserializer<LocalDate> dateDeser =
        (json, type, ctx) -> LocalDate.parse(json.getAsString());
    return new GsonBuilder()
        .setPrettyPrinting()
        .registerTypeAdapter(Instant.class, instantSer)
        .registerTypeAdapter(Instant.class, instantDeser)
        .registerTypeAdapter(LocalDate.class, dateSer)
        .registerTypeAdapter(LocalDate.class, dateDeser)
        .create();
  }

  /**
   * Parses and validates a JSON envelope's {@code schemaVersion} integer before full payload
   * deserialization, rejecting future versions with {@link SchemaVersionException} and missing or
   * non-positive versions with {@link IOException}.
   *
   * @param raw UTF-8 JSON content
   * @param sourceLabel file or archive label for diagnostics
   * @return parsed root {@link JsonObject}
   * @throws IOException if JSON is malformed or missing a valid positive integer {@code
   *     schemaVersion}
   */
  public static JsonObject parseAndValidateSchemaHeader(String raw, String sourceLabel)
      throws IOException {
    final JsonElement parsed;
    try {
      parsed = JsonParser.parseString(raw);
    } catch (RuntimeException ex) {
      throw new IOException("Malformed JSON in " + sourceLabel + ": " + ex.getMessage(), ex);
    }
    if (!parsed.isJsonObject()) {
      throw new IOException("Expected JSON object envelope in " + sourceLabel);
    }
    JsonObject obj = parsed.getAsJsonObject();
    int version = extractSchemaVersion(obj, sourceLabel);
    if (version > ToolboxConstants.SCHEMA_VERSION) {
      throw new SchemaVersionException(version, ToolboxConstants.SCHEMA_VERSION);
    }
    if (version < 1) {
      throw new IOException("Invalid schemaVersion " + version + " in " + sourceLabel);
    }
    return obj;
  }

  private static int extractSchemaVersion(JsonObject obj, String sourceLabel) throws IOException {
    JsonElement versionEl = obj.get("schemaVersion");
    if (versionEl == null
        || !versionEl.isJsonPrimitive()
        || !versionEl.getAsJsonPrimitive().isNumber()) {
      throw new IOException("Missing or non-numeric schemaVersion in " + sourceLabel);
    }
    try {
      BigDecimal bd = versionEl.getAsBigDecimal();
      return bd.intValueExact();
    } catch (ArithmeticException | NumberFormatException ex) {
      throw new IOException("Non-integer schemaVersion in " + sourceLabel, ex);
    }
  }

  /**
   * Reads a versioned list from {@code path}, falling back to {@code .bak} if needed.
   *
   * @param path target JSON file
   * @param itemType element class
   * @param <T> element type
   * @return immutable list of stored items (empty when neither file exists)
   * @throws IOException if reading fails cleanly across primary and backup files
   */
  public <T> List<T> readList(Path path, Class<T> itemType) throws IOException {
    Objects.requireNonNull(path, "path");
    Objects.requireNonNull(itemType, "itemType");
    Type envelopeType = TypeToken.getParameterized(SchemaEnvelope.class, itemType).getType();
    SchemaEnvelope<T> envelope = readWithBackup(path, envelopeType);
    return envelope == null ? List.of() : envelope.items();
  }

  /**
   * Atomically writes {@code items} wrapped in a versioned {@link SchemaEnvelope}.
   *
   * @param path target JSON file
   * @param items list to persist
   * @param itemType element class
   * @param <T> element type
   * @throws IOException if writing fails
   */
  public <T> void writeList(Path path, List<T> items, Class<T> itemType) throws IOException {
    Objects.requireNonNull(path, "path");
    Objects.requireNonNull(itemType, "itemType");
    SchemaEnvelope<T> envelope =
        new SchemaEnvelope<>(ToolboxConstants.SCHEMA_VERSION, items == null ? List.of() : items);
    Type envelopeType = TypeToken.getParameterized(SchemaEnvelope.class, itemType).getType();
    writeAtomic(path, gson.toJson(envelope, envelopeType));
  }

  /**
   * Reads a single typed object wrapped in {@link ObjectEnvelope}, returning {@code defaultValue}
   * when absent.
   *
   * @param path target JSON file
   * @param objectType object class
   * @param defaultValue fallback when no file exists
   * @param <T> object type
   * @return decoded object or {@code defaultValue}
   * @throws IOException if reading fails
   */
  public <T> T readObject(Path path, Class<T> objectType, T defaultValue) throws IOException {
    Objects.requireNonNull(path, "path");
    Objects.requireNonNull(objectType, "objectType");
    Type envelopeType = TypeToken.getParameterized(ObjectEnvelope.class, objectType).getType();
    ObjectEnvelope<T> envelope = readWithBackup(path, envelopeType);
    if (envelope == null || envelope.value == null) {
      return defaultValue;
    }
    return envelope.value;
  }

  /**
   * Atomically writes a single typed object wrapped in {@link ObjectEnvelope}.
   *
   * @param path target JSON file
   * @param value value to serialize
   * @param objectType value class
   * @param <T> object type
   * @throws IOException if writing fails
   */
  public <T> void writeObject(Path path, T value, Class<T> objectType) throws IOException {
    Objects.requireNonNull(path, "path");
    Objects.requireNonNull(objectType, "objectType");
    ObjectEnvelope<T> envelope = new ObjectEnvelope<>(ToolboxConstants.SCHEMA_VERSION, value);
    Type envelopeType = TypeToken.getParameterized(ObjectEnvelope.class, objectType).getType();
    writeAtomic(path, gson.toJson(envelope, envelopeType));
  }

  /**
   * Atomically deletes {@code path} and its sibling {@code .bak} file under the store's lock.
   *
   * @param path primary JSON file path
   * @throws IOException if deletion fails
   */
  public synchronized void deleteWithBackup(Path path) throws IOException {
    Objects.requireNonNull(path, "path");
    Files.deleteIfExists(path);
    Files.deleteIfExists(backupPath(path));
  }

  private synchronized <R> R readWithBackup(Path path, Type targetType) throws IOException {
    if (Files.exists(path)) {
      try {
        return decodeFile(path, targetType);
      } catch (IOException primaryFailure) {
        Path backup = backupPath(path);
        if (Files.exists(backup)) {
          return recoverFromBackup(path, backup, targetType, primaryFailure);
        }
        throw new IOException("Corrupt or unreadable JSON file: " + path, primaryFailure);
      }
    }
    Path backup = backupPath(path);
    if (Files.exists(backup)) {
      return decodeFile(backup, targetType);
    }
    return null;
  }

  private <R> R recoverFromBackup(
      Path path, Path backup, Type targetType, IOException primaryFailure) throws IOException {
    try {
      R recovered = decodeFile(backup, targetType);
      LOGGER.log(
          Level.WARNING, "Recovered " + path.getFileName() + " from .bak backup", primaryFailure);
      return recovered;
    } catch (IOException backupFailure) {
      primaryFailure.addSuppressed(backupFailure);
      throw new IOException(
          "Corrupt or unreadable JSON file (and backup): " + path, primaryFailure);
    }
  }

  private <R> R decodeFile(Path file, Type targetType) throws IOException {
    String raw = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    if (raw.isBlank()) {
      throw new IOException("Empty JSON file: " + file);
    }
    JsonObject root = parseAndValidateSchemaHeader(raw, file.toString());
    try {
      R decoded = gson.fromJson(root, targetType);
      if (decoded == null) {
        throw new IOException("Null decoded payload in " + file);
      }
      return decoded;
    } catch (RuntimeException ex) {
      throw new IOException("Invalid JSON content in " + file + ": " + ex.getMessage(), ex);
    }
  }

  private synchronized void writeAtomic(Path path, String json) throws IOException {
    Path parent = path.getParent();
    if (parent != null) {
      Files.createDirectories(parent);
    }
    Path tmpDir = parent != null ? parent : Paths.get(".");
    Path fileName = path.getFileName();
    String base = fileName == null ? "store" : fileName.toString();
    String prefix = (base.length() < 2 ? "btb-" + base : base) + ".";
    Path tmp = Files.createTempFile(tmpDir, prefix, ".tmp");
    Path backup = backupPath(path);
    IOException primaryFailure = null;
    try {
      Files.write(tmp, json.getBytes(StandardCharsets.UTF_8));
      backupIfSafe(path, backup);
      moveAtomicOrReplace(tmp, path);
    } catch (IOException ex) {
      primaryFailure = ex;
      throw ex;
    } finally {
      deleteTempQuietly(tmp, primaryFailure);
    }
  }

  private static void backupIfSafe(Path path, Path backup) throws IOException {
    if (!Files.exists(path)) {
      return;
    }
    if (Files.size(path) == 0L && Files.exists(backup)) {
      return;
    }
    Files.copy(path, backup, StandardCopyOption.REPLACE_EXISTING);
  }

  private static void deleteTempQuietly(Path tmp, IOException primaryFailure) throws IOException {
    try {
      Files.deleteIfExists(tmp);
    } catch (IOException cleanupEx) {
      if (primaryFailure != null) {
        primaryFailure.addSuppressed(cleanupEx);
      } else {
        throw cleanupEx;
      }
    }
  }

  private static void moveAtomicOrReplace(Path tmp, Path path) throws IOException {
    try {
      Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException atomicUnsupported) {
      Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
    }
  }

  private Path backupPath(Path path) {
    return path.resolveSibling(path.getFileName() + ".bak");
  }

  private static final class ObjectEnvelope<T> {
    final int schemaVersion;
    final T value;

    ObjectEnvelope(int schemaVersion, T value) {
      this.schemaVersion = schemaVersion;
      this.value = value;
    }
  }
}
