package io.github.neoramm.deltapets.api.model;

/**
 * Arithmetic operation applied when combining or modifying numeric values.
 */
public enum ValueOperation {
  /**
   * Adds the modifier amount flatly to the base value.
   */
  ADD,
  /**
   * Scales the base value by the modifier factor.
   */
  MULTIPLY
}
