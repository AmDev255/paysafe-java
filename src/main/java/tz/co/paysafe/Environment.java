package tz.co.paysafe;

import tz.co.paysafe.errors.ConfigurationException;

/** Sandbox or production, derived from the key prefix. */
public enum Environment {
  TEST,
  LIVE;

  public static Environment fromApiKey(String apiKey) {
    if (apiKey.startsWith("paysafe_test_")) {
      return TEST;
    }
    if (apiKey.startsWith("paysafe_live_")) {
      return LIVE;
    }
    throw new ConfigurationException("API key must start with paysafe_test_ or paysafe_live_");
  }

  public boolean isLive() {
    return this == LIVE;
  }
}
