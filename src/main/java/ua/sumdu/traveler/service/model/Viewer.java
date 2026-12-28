package ua.sumdu.traveler.service.model;

public record Viewer(Long userId, String username, boolean admin) {
    public static final Viewer ANONYMOUS = new Viewer(null, null, false);

    public boolean isAnonymous() {
        return userId == null;
    }
}
