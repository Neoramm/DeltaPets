package io.github.neoramm.deltapets.api.model;

/**
 * Input mechanism through which a player renames a pet.
 */
public enum PetRenameChannel {
  /**
   * Renaming submitted through a virtual or physical anvil GUI.
   */
  ANVIL,
  /**
   * Renaming submitted through an interactive sign editor.
   */
  SIGN,
  /**
   * Renaming submitted via a chat input prompt.
   */
  CHAT,
  /**
   * Renaming submitted directly through a player or console command.
   */
  COMMAND,
  /**
   * Renaming submitted through a native Paper dialog prompt.
   */
  DIALOG
}
