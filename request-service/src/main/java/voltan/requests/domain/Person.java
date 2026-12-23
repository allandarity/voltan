package voltan.requests.domain;

/** Someone who asks for films. The name is how they were called when they asked. */
public record Person(String id, String name) {
    public Person {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A person needs an ID");
        }
    }
}
