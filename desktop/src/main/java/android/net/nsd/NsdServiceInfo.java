package android.net.nsd;

import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;

public final class NsdServiceInfo {
    private String serviceName;
    private String serviceType;
    private int port;
    private InetAddress host;
    private final Map<String, byte[]> attributes = new HashMap<>();

    public String getServiceName() { return serviceName; }
    public void setServiceName(String v) { serviceName = v; }
    public String getServiceType() { return serviceType; }
    public void setServiceType(String v) { serviceType = v; }
    public int getPort() { return port; }
    public void setPort(int v) { port = v; }
    public InetAddress getHost() { return host; }
    public void setHost(InetAddress v) { host = v; }
    public java.util.List<InetAddress> getHostAddresses() { return host == null ? java.util.List.of() : java.util.List.of(host); }
    public void setAttribute(String key, String value) { attributes.put(key, value == null ? null : value.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    public void removeAttribute(String key) { attributes.remove(key); }
    public Map<String, byte[]> getAttributes() { return attributes; }
}
