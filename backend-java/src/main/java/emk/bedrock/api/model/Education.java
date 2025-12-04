package emk.bedrock.api.model;

public record Education(
        String degree,
        String institution,
        String year
) {
    @Override
    public String toString() {
        return "{" +
                "degree='" + degree + '\'' +
                ", institution='" + institution + '\'' +
                ", year='" + year + '\'' +
                '}';
    }
}
