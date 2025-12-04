package emk.bedrock.api.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Arrays;
import java.util.Map;

public class Facts {
    private String full_name;
    private String name;
    private String current_role;
    private String location;
    private String email;
    private String linkedin;
    private String[] specialities;
    private int years_experience;
    private Education education;

//    @JsonProperty("education")
//    private void unpackNested(Map<String,Object> education) {
//        this.education = new Education((String) education.get("degree"), (String)education.get("institution"), (String)education.get("year"));
//    }

    public String getFull_name() {
        return full_name;
    }

    public String getName() {
        return name;
    }

    public String getCurrent_role() {
        return current_role;
    }

    public String getLocation() {
        return location;
    }

    public String getEmail() {
        return email;
    }

    public String getLinkedin() {
        return linkedin;
    }

    public String[] getSpecialities() {
        return specialities;
    }

    public int getYears_experience() {
        return years_experience;
    }

    public Education getEducation() {
        return education;
    }

    @Override
    public String toString() {
        return "{" +
                "full_name='" + full_name + '\'' +
                ", name='" + name + '\'' +
                ", current_role='" + current_role + '\'' +
                ", location='" + location + '\'' +
                ", email='" + email + '\'' +
                ", linkedin='" + linkedin + '\'' +
                ", specialities=" + Arrays.toString(specialities) +
                ", years_experience=" + years_experience +
                ", education='" + education + '\'' +
                '}';
    }
}
