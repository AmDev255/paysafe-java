package tz.co.paysafe.params;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class CreatePaymentParams {
  private Long amount;
  private String currency;
  private CustomerParams customer;
  private String reference;
  private String description;
  private Map<String, Object> metadata;
  private Integer expiresIn;
  private String channel;

  public static CreatePaymentParams of(long amount, String phone) {
    return new CreatePaymentParams().amount(amount).customer(new CustomerParams().phone(phone));
  }

  public CreatePaymentParams amount(long amount) {
    this.amount = amount;
    return this;
  }

  public CreatePaymentParams currency(String currency) {
    this.currency = currency;
    return this;
  }

  public CreatePaymentParams customer(CustomerParams customer) {
    this.customer = customer;
    return this;
  }

  public CreatePaymentParams reference(String reference) {
    this.reference = reference;
    return this;
  }

  public CreatePaymentParams description(String description) {
    this.description = description;
    return this;
  }

  public CreatePaymentParams metadata(Map<String, Object> metadata) {
    this.metadata = metadata;
    return this;
  }

  /** Seconds until the payment expires, 60 to 900. */
  public CreatePaymentParams expiresIn(int expiresIn) {
    this.expiresIn = expiresIn;
    return this;
  }

  /** mpesa, tigopesa, airtel or halopesa; inferred from the phone prefix when omitted. */
  public CreatePaymentParams channel(String channel) {
    this.channel = channel;
    return this;
  }

  public Long getAmount() {
    return amount;
  }

  public String getCurrency() {
    return currency;
  }

  public CustomerParams getCustomer() {
    return customer;
  }

  public String getReference() {
    return reference;
  }

  public String getDescription() {
    return description;
  }

  public Map<String, Object> getMetadata() {
    return metadata;
  }

  public Integer getExpiresIn() {
    return expiresIn;
  }

  public String getChannel() {
    return channel;
  }

  @JsonInclude(JsonInclude.Include.NON_NULL)
  public static final class CustomerParams {
    private String phone;
    private String name;
    private String email;

    public CustomerParams phone(String phone) {
      this.phone = phone;
      return this;
    }

    public CustomerParams name(String name) {
      this.name = name;
      return this;
    }

    public CustomerParams email(String email) {
      this.email = email;
      return this;
    }

    public String getPhone() {
      return phone;
    }

    public String getName() {
      return name;
    }

    public String getEmail() {
      return email;
    }
  }
}
