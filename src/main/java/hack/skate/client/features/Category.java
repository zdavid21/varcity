package hack.skate.client.features;

public enum Category {
    COMBAT("Combat"),
    MOVEMENT("Movement"),
    RENDER("Render"),
    CLIENT("Client"),
    PLAYER("Player");

    public String name = "";

    Category(final String name) {
        this.name = name;
    }
}
