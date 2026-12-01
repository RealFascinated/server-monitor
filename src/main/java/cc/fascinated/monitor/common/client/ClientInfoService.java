package cc.fascinated.monitor.common.client;

import cc.fascinated.monitor.common.security.EncryptionService;
import cc.fascinated.monitor.common.web.ClientRequestUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

/** Captures and encrypts client details for storage. */
@Service
public class ClientInfoService {
    private final EncryptionService encryptionService;

    public ClientInfoService(EncryptionService encryptionService) {
        this.encryptionService = encryptionService;
    }

    /** Builds the client info for a request, encrypting the address. */
    public ClientInfo capture(HttpServletRequest request) {
        String ip = ClientRequestUtils.clientIp(request);
        String userAgent = ClientRequestUtils.userAgent(request);
        String ipEncrypted = ip != null && !ip.isBlank() ? this.encryptionService.encrypt(ip) : null;
        return new ClientInfo(ipEncrypted, userAgent);
    }
}
