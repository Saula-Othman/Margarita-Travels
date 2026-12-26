package tn.esprit.mrgarita.payment.finance;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="payment_wallets")
public class Wallet {
    @Id String userId;
    @Version Long revision;
    @Column(precision=18,scale=2)
    BigDecimal balance = BigDecimal.ZERO;
}
