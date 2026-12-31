package spotify.controller;

import spotify.model.*;

/** EDT only. Dashboard supplies the full admin data. */
public interface Screen {
    void bind(Actions actions);
    void loginError(String message);
    void busy(boolean writing);
    void dashboard(Dashboard data);
    void saved();
    void error(String message);
    void dispose();
}
