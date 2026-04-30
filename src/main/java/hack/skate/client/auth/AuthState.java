package hack.skate.client.auth;

public enum AuthState {
    UNAUTHENTICATED,
    AUTHENTICATED,
    EXPIRED,
    NETWORK_ERROR,
    SERVER_ERROR
}
