package com.sojib.meghghor;

/**
 * Build-time Telegram API keys.
 * Get them once from https://my.telegram.org → API development tools.
 * Leave API_ID = 0 in the public open-source repo: the app then asks for the keys once on first launch.
 * Put your own keys here before building a release APK, and users will only see the phone + code login.
 */
public final class Config {
    public static final int API_ID = 0;
    public static final String API_HASH = "";
    public static final String STORAGE_TITLE = "মেঘঘর ☁ Storage";
    public static final String STORAGE_MARK = "meghghor-storage-v1";
    public static final long PART_SIZE = 1900L * 1024 * 1024;   // split files bigger than this (Telegram limit 2 GB)
    public static final String GITHUB = "https://github.com/";
}
