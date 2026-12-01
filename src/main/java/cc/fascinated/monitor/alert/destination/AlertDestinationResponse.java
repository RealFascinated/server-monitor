package cc.fascinated.monitor.alert.destination;

/** The stored webhook URL is a secret, so only a masked form is ever returned. */
public record AlertDestinationResponse(long id, String name, AlertDestination type, String maskedUrl, long groupCount) {

    /** Builds the response from the stored destination, with the target masked. */
    public static AlertDestinationResponse from(AlertDestinationRow row, String maskedUrl, long groupCount) {
        return new AlertDestinationResponse(row.getId(), row.getName(), row.getType(), maskedUrl, groupCount);
    }
}
