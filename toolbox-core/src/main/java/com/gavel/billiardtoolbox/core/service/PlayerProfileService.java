/*
 * Copyright (c) 2026 John J. Gavel
 * SPDX-License-Identifier: MIT
 */

package com.gavel.billiardtoolbox.core.service;

import com.gavel.billiardtoolbox.core.model.PlayerProfile;
import com.gavel.billiardtoolbox.core.model.ToolboxConstants;
import com.gavel.billiardtoolbox.core.model.ValidationUtils;
import com.gavel.billiardtoolbox.core.storage.LocalRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/** Manages Saved Player Profiles and dynamic profile name resolution across history records. */
public final class PlayerProfileService {

  private final LocalRepository repository;
  private final Clock clock;

  /**
   * Creates a profile service backed by {@code repository}.
   *
   * @param repository local JSON repository
   * @param clock injected clock for deterministic timestamps
   */
  public PlayerProfileService(LocalRepository repository, Clock clock) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  /**
   * Lists all saved player profiles sorted with primary user first.
   *
   * @return immutable list of profiles
   * @throws IOException if storage fails
   */
  public List<PlayerProfile> listProfiles() throws IOException {
    return repository.loadPlayers();
  }

  /**
   * Creates a new saved player profile enforcing case-insensitive uniqueness.
   *
   * @param name display name
   * @param eightBallSl default 8-Ball SL ({@code 2..7})
   * @param nineBallSl default 9-Ball SL ({@code 1..9})
   * @param primaryUser whether this profile represents the primary owner ("Me")
   * @return saved profile
   * @throws IOException if storage fails
   */
  public PlayerProfile createProfile(
      String name, int eightBallSl, int nineBallSl, boolean primaryUser) throws IOException {
    String clean =
        ValidationUtils.requireSingleLine(
            name, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "PlayerProfile.name");
    List<PlayerProfile> existing = new ArrayList<>(repository.loadPlayers());
    ensureUniqueName(existing, clean, null);
    Instant now = clock.instant();
    if (primaryUser) {
      existing = clearPrimaryFlag(existing, now);
    }
    PlayerProfile created =
        new PlayerProfile(
            UUID.randomUUID().toString(), clean, eightBallSl, nineBallSl, primaryUser, now);
    existing.add(created);
    repository.savePlayers(existing);
    return created;
  }

  /**
   * Updates an existing saved player profile; dynamic renames automatically resolve across history
   * linked by {@code profileId}.
   *
   * @param profileId profile UUID
   * @param name updated name
   * @param eightBallSl updated 8-Ball SL ({@code 2..7})
   * @param nineBallSl updated 9-Ball SL ({@code 1..9})
   * @param primaryUser primary user toggle
   * @return updated profile
   * @throws IOException if storage fails
   */
  public PlayerProfile updateProfile(
      String profileId, String name, int eightBallSl, int nineBallSl, boolean primaryUser)
      throws IOException {
    String id = ValidationUtils.requireId(profileId, "profileId");
    String clean =
        ValidationUtils.requireSingleLine(
            name, ToolboxConstants.MAX_PLAYER_NAME_LENGTH, "PlayerProfile.name");
    List<PlayerProfile> existing = new ArrayList<>(repository.loadPlayers());
    ensureUniqueName(existing, clean, id);
    Instant now = clock.instant();
    if (primaryUser) {
      existing = clearPrimaryFlag(existing, now);
    }
    PlayerProfile updated = new PlayerProfile(id, clean, eightBallSl, nineBallSl, primaryUser, now);
    replaceById(existing, updated);
    repository.savePlayers(existing);
    return updated;
  }

  /**
   * Deletes a saved player profile by ID (historical matches keep their fallback name snapshots).
   *
   * @param profileId profile ID to remove
   * @throws IOException if storage fails
   */
  public void deleteProfile(String profileId) throws IOException {
    String id = ValidationUtils.requireId(profileId, "profileId");
    List<PlayerProfile> filtered =
        repository.loadPlayers().stream()
            .filter(p -> !p.id().equals(id))
            .collect(Collectors.toList());
    repository.savePlayers(filtered);
  }

  /**
   * Builds a {@code profileId -> name} lookup map for dynamic history rendering.
   *
   * @return map of profile IDs to current profile names
   * @throws IOException if storage fails
   */
  public Map<String, String> nameMap() throws IOException {
    return repository.loadPlayers().stream()
        .collect(Collectors.toMap(PlayerProfile::id, PlayerProfile::name, (a, b) -> b));
  }

  /**
   * Resolves a player's current display name using {@code profileId} when still present, falling
   * back to {@code fallbackSnapshot}.
   *
   * @param names lookup map from {@link #nameMap()}
   * @param profileId nullable linked profile UUID
   * @param fallbackSnapshot saved fallback player name
   * @return resolved display name
   */
  public static String resolveName(
      Map<String, String> names, String profileId, String fallbackSnapshot) {
    if (PlayerProfile.isGenericId(profileId)) {
      return ToolboxConstants.GENERIC_PLAYER_NAME;
    }
    if (profileId != null && names != null) {
      String liveName = names.get(profileId);
      if (liveName != null && !liveName.isBlank()) {
        return liveName;
      }
    }
    return fallbackSnapshot == null ? "" : fallbackSnapshot;
  }

  private static void ensureUniqueName(List<PlayerProfile> list, String name, String ignoreId) {
    String lower = name.toLowerCase(Locale.ROOT);
    for (PlayerProfile p : list) {
      if (!p.id().equals(ignoreId) && p.name().toLowerCase(Locale.ROOT).equals(lower)) {
        throw new IllegalArgumentException("Duplicate player profile name: " + name);
      }
    }
  }

  private static List<PlayerProfile> clearPrimaryFlag(List<PlayerProfile> list, Instant now) {
    List<PlayerProfile> result = new ArrayList<>(list.size());
    for (PlayerProfile p : list) {
      if (p.primaryUser()) {
        result.add(
            new PlayerProfile(p.id(), p.name(), p.eightBallSl(), p.nineBallSl(), false, now));
      } else {
        result.add(p);
      }
    }
    return result;
  }

  private static void replaceById(List<PlayerProfile> list, PlayerProfile updated) {
    for (int i = 0; i < list.size(); i++) {
      if (list.get(i).id().equals(updated.id())) {
        list.set(i, updated);
        return;
      }
    }
    throw new IllegalArgumentException("Player profile not found: " + updated.id());
  }
}
