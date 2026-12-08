package ca.sheridancollege.aljanmus.beans;

import java.math.BigDecimal;
import java.time.YearMonth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "revenue_targets")
public class RevenueTarget {

    @Id
    private Integer id;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(precision = 10, scale = 2)
    private BigDecimal earned;

    @Column(length = 7)
    private String earnedMonth;

    protected RevenueTarget() {
    }

    public RevenueTarget(Integer id, BigDecimal amount, BigDecimal earned, YearMonth month) {
        this.id = id;
        this.amount = amount;
        this.earned = earned;
        this.earnedMonth = month.toString();
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getEarnedFor(YearMonth month) {
        if (earned != null && month.toString().equals(earnedMonth)) {
            return earned;
        }
        return BigDecimal.ZERO;
    }
}