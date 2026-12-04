package com.bidda.auction.common;

public final class Usernames {

    private Usernames() {
    }

    public static String mask(String username) {
        if (username == null || username.isEmpty()) {
            return username;
        }
        if (username.length() <= 2) {
            return username.charAt(0) + "***";
        }
        return username.charAt(0) + "***" + username.charAt(username.length() - 1);
    }
}
