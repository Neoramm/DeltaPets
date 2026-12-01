package io.github.neoramm.deltapets.api.model;

/**
 * Quality tier of a pet instance providing a baseline multiplier for stats or scaling.
 */
public enum PetGrade {
  /**
   * Lowest quality grade with baseline stat scaling.
   */
  F(1.0),
  /**
   * Entry-tier grade offering a modest stat bonus.
   */
  D(1.1),
  /**
   * Below-average grade providing moderate stat scaling.
   */
  C(1.25),
  /**
   * Standard competitive grade with balanced stat growth.
   */
  B(1.45),
  /**
   * High-quality grade granting strong stat scaling.
   */
  A(1.7),
  /**
   * Elite grade with high stat amplification.
   */
  S(2.0),
  /**
   * Ultra-rare grade providing superior stat amplification.
   */
  SS(2.4),
  /**
   * Pinnacle perfection grade offering maximum baseline stat scaling.
   */
  SSS(3.0);

  private final double defaultMultiplier;

  PetGrade(final double defaultMultiplier) {
    this.defaultMultiplier = defaultMultiplier;
  }

  /**
   * Returns the default stat multiplier associated with this quality grade.
   */
  public double defaultMultiplier() {
    return defaultMultiplier;
  }
}
