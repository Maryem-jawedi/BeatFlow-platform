package tn.ensi.psm.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String nom;

    private String tel;

    @Email
    private String email;

    private String adresse;

    @JsonIgnore   
    @OneToMany(mappedBy = "client", cascade = CascadeType.REMOVE)
    private List<Projet> projets = new ArrayList<>();
}