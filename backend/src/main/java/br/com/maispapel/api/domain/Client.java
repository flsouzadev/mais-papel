package br.com.maispapel.api.domain;

import br.com.maispapel.api.domain.enums.ShippingMethod;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "clients")
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "shipping_method", nullable = false)
    private ShippingMethod shippingMethod;

    @Embedded
    private Address address;

    // Campos específicos de Correios e Betel
    @Column(name = "shipping_cost", precision = 12, scale = 2)
    private BigDecimal shippingCost;

    @Column(name = "delivery_day")
    private String deliveryDay;

    @Column(name = "delivery_date")
    private LocalDate deliveryDate;

    // Pipeline de status de 5 etapas
    @Column(name = "payment_received", nullable = false)
    private boolean paymentReceived = false;

    @Column(name = "product_ready", nullable = false)
    private boolean productReady = false;

    @Column(name = "label_generated", nullable = false)
    private boolean labelGenerated = false;

    @Column(name = "product_posted", nullable = false)
    private boolean productPosted = false;

    @Column(name = "tracking_finalized", nullable = false)
    private boolean trackingFinalized = false;

    @OneToMany(mappedBy = "client", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Purchase> purchases = new ArrayList<>();

    public Client() {}

    public void addPurchase(Purchase purchase) {
        purchases.add(purchase);
        purchase.setClient(this);
    }

    public void removePurchase(Purchase purchase) {
        purchases.remove(purchase);
        purchase.setClient(null);
    }

    // Getters e Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public ShippingMethod getShippingMethod() { return shippingMethod; }
    public void setShippingMethod(ShippingMethod shippingMethod) { this.shippingMethod = shippingMethod; }

    public Address getAddress() { return address; }
    public void setAddress(Address address) { this.address = address; }

    public BigDecimal getShippingCost() { return shippingCost; }
    public void setShippingCost(BigDecimal shippingCost) { this.shippingCost = shippingCost; }

    public String getDeliveryDay() { return deliveryDay; }
    public void setDeliveryDay(String deliveryDay) { this.deliveryDay = deliveryDay; }

    public LocalDate getDeliveryDate() { return deliveryDate; }
    public void setDeliveryDate(LocalDate deliveryDate) { this.deliveryDate = deliveryDate; }

    public boolean isPaymentReceived() { return paymentReceived; }
    public void setPaymentReceived(boolean paymentReceived) { this.paymentReceived = paymentReceived; }

    public boolean isProductReady() { return productReady; }
    public void setProductReady(boolean productReady) { this.productReady = productReady; }

    public boolean isLabelGenerated() { return labelGenerated; }
    public void setLabelGenerated(boolean labelGenerated) { this.labelGenerated = labelGenerated; }

    public boolean isProductPosted() { return productPosted; }
    public void setProductPosted(boolean productPosted) { this.productPosted = productPosted; }

    public boolean isTrackingFinalized() { return trackingFinalized; }
    public void setTrackingFinalized(boolean trackingFinalized) { this.trackingFinalized = trackingFinalized; }

    public List<Purchase> getPurchases() { return purchases; }
    public void setPurchases(List<Purchase> purchases) { this.purchases = purchases; }
}