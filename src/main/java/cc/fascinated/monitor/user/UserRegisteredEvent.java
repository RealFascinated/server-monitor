package cc.fascinated.monitor.user;

/**
 * Published inside the registration transaction once a new account has been saved.
 *
 * @param userId the id of the newly registered user
 */
public record UserRegisteredEvent(long userId) {
}
