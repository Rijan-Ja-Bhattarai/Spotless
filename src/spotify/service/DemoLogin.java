package spotify.service;

import java.util.Arrays;

/** Public demo account for the coursework interface. Anyone can access the local CSV. */
public final class DemoLogin {
    public boolean accepts(String username, char[] password) {
        return "admin".equals(username.strip()) && Arrays.equals(password, "demo".toCharArray());
    }
}
