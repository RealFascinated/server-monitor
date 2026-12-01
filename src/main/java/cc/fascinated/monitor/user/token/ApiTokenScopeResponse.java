package cc.fascinated.monitor.user.token;

/** One scope a token can be granted, with the description shown in the UI. */
public record ApiTokenScopeResponse(String id, String description) {}
