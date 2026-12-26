package org.devore.lang.token;

import org.devore.exception.DevoreRuntimeException;

import java.math.BigDecimal;
import java.math.BigInteger;

public class DFraction extends DNumber {
    public final BigInteger numerator;
    public final BigInteger denominator;

    protected DFraction(BigInteger numerator, BigInteger denominator) {
        if (denominator.signum() == 0)
            throw new DevoreRuntimeException("分母不能为0");
        if (denominator.signum() < 0) {
            numerator = numerator.negate();
            denominator = denominator.negate();
        }
        BigInteger gcd = numerator.gcd(denominator);
        this.numerator = numerator.divide(gcd);
        this.denominator = denominator.divide(gcd);
    }

    @Override
    public BigInteger toBigInteger() {
        return numerator.divide(denominator);
    }

    @Override
    public BigDecimal toBigDecimal() {
        return new BigDecimal(numerator).divide(new BigDecimal(denominator), java.math.MathContext.DECIMAL128);
    }

    @Override
    public String type() {
        return "fraction";
    }

    @Override
    protected String str() {
        return numerator + "/" + denominator;
    }
}
