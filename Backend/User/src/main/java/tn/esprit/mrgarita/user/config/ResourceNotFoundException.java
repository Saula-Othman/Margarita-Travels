package tn.esprit.mrgarita.user.config;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, String id) {
        super(resource + " " + id + " not found");
    }
}
