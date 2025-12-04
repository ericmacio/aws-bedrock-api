package emk.bedrock.api.model;

public record CountryInfo(
        String name,
        String capital,
        int inhabitants,
        String area,
        String pseudo,
        String president
) {
    @Override
    public String toString() {
        return "CountryInfo{" +
                "name='" + name + '\'' +
                ", capital='" + capital + '\'' +
                ", inhabitants=" + inhabitants +
                ", area='" + area + '\'' +
                ", pseudo='" + pseudo + '\'' +
                ", president='" + president + '\'' +
                '}';
    }
}
