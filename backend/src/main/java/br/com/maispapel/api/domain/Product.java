package br.com.maispapel.api.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;


@Entity // Diz ao Spring: "Isso é uma tabela no banco"
@Table(name = "products") // Força o nome da tabela no plural para seguir o legado do Supabase
public class Product  {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    // Construtor vazio obrigatório para o JPA
    public Product() {
    }

    // Getters e Setters
    // (Dica de IA: Você pode pedir para o GitHub Copilot gerar os getters e setters para você, 
    // ou se adicionou a biblioteca Lombok no Spring Initializr, basta apagar isso e 
    // colocar um @Data lá em cima, antes do @Entity).
    
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
}