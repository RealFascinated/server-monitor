package cc.fascinated.monitor.user.token;

/** The only time the raw token is ever returned. */
public record ApiTokenCreatedResponse(String token, ApiTokenResponse info) {}
