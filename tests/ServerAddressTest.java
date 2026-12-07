import online.playy.wasp.ServerAddress;

public class ServerAddressTest {
    private static int count = 0;
    private static void check(boolean ok, String message) { count++; if (!ok) throw new AssertionError(message); }
    private static void expectBad(String input) {
        boolean threw = false;
        try { ServerAddress.normalize(input); } catch (IllegalArgumentException e) { threw = true; }
        check(threw, "Expected rejection: " + input);
    }
    public static void main(String[] args) {
        check("https://s1.playy.online/".equals(ServerAddress.normalize("s1.playy.online")), "scheme default");
        check("https://s1.playy.online/".equals(ServerAddress.normalize("https://s1.playy.online/#artists")), "hash removed");
        check("http://3.25.57.44:8080/".equals(ServerAddress.normalize("http://3.25.57.44:8080")), "IP port");
        check(ServerAddress.isAllowedNavigation("https://s1.playy.online/", "https://s1.playy.online/#listened"), "hash nav");
        check(ServerAddress.isAllowedNavigation("https://s1.playy.online/", "https://s1.playy.online/admin"), "admin nav");
        check(!ServerAddress.isAllowedNavigation("https://s1.playy.online/", "https://phishing.example/login"), "external origin");
        check(!ServerAddress.isAllowedNavigation("https://s1.playy.online/", "http://s1.playy.online/login"), "downgrade");
        check(!ServerAddress.isAllowedNavigation("https://s1.playy.online/", "javascript:alert(1)"), "script scheme");
        check(ServerAddress.isAllowedNavigation("http://server.test/", "https://server.test/"), "https upgrade");
        check(ServerAddress.isAllowedNavigation("http://server.test:8080/", "https://server.test:8080/"), "secure upgrade on same port");
        expectBad("ftp://example.com");
        expectBad("https://user:pass@example.com");
        expectBad("http://example.com:99999");
        expectBad("https://");
        expectBad("");
        System.out.println("PASS: " + count + " server/address checks");
    }
}
