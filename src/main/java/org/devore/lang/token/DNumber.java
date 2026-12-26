package org.devore.lang.token;

import org.devore.exception.DevoreRuntimeException;
import org.devore.utils.NumberUtils;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/**
 * 数字
 */
public abstract class DNumber extends DToken {
    public static DNumber valueOf(long n) {
        return DNumber.valueOf(BigInteger.valueOf(n));
    }

    public static DNumber valueOf(double n) {
        return DNumber.valueOf(BigDecimal.valueOf(n));
    }

    public static DNumber valueOf(BigInteger n) {
        return new DInt(n);
    }

    public static DNumber valueOf(BigInteger numerator, BigInteger denominator) {
        if (denominator.equals(BigInteger.ONE)) return valueOf(numerator);
        return new DFraction(numerator, denominator);
    }

    public static DNumber valueOf(BigDecimal n) {
        if (NumberUtils.isInt(n)) return new DInt(n.toBigInteger());
        BigInteger[] fraction = NumberUtils.approximateFractionParts(n);
        if (fraction[0].compareTo(BigInteger.valueOf(1000)) > 0 || fraction[1].compareTo(BigInteger.valueOf(1000)) > 0
        || fraction[0].compareTo(BigInteger.valueOf(-1000)) < 0 || fraction[1].compareTo(BigInteger.valueOf(-1000)) < 0)
            return floatValueOf(n);
        return valueOf(fraction[0], fraction[1]);
    }

    public static DNumber floatValueOf(BigDecimal n) {
        return new DFloat(n.stripTrailingZeros());
    }

    /**
     * 加法运算
     *
     * @param a 数值
     * @return 结果
     */
    public DNumber add(DNumber a) {
        if (isExact(this) && isExact(a)) return add(exact(this), exact(a), false, false);
        return DNumber.valueOf(this.toBigDecimal().add(a.toBigDecimal()));
    }

    /**
     * 减法运算
     *
     * @param a 数值
     * @return 结果
     */
    public DNumber sub(DNumber a) {
        if (isExact(this) && isExact(a)) return add(exact(this), exact(a), true, false);
        return DNumber.valueOf(this.toBigDecimal().subtract(a.toBigDecimal()));
    }

    /**
     * 乘法运算
     *
     * @param a 数值
     * @return 结果
     */
    public DNumber mul(DNumber a) {
        if (isExact(this) && isExact(a)) return add(exact(this), exact(a), false, true);
        return DNumber.valueOf(this.toBigDecimal().multiply(a.toBigDecimal()));
    }

    /**
     * 除法运算
     *
     * @param a 数值
     * @return 结果
     */
    public DNumber div(DNumber a) {
        if (a.toBigDecimal().compareTo(BigDecimal.ZERO) == 0)
            throw new DevoreRuntimeException("除数不能为0, 被除数=" + this + ", 除数=" + a);
        if (isExact(this) && isExact(a)) {
            BigInteger[] left = exact(this), right = exact(a);
            return valueOf(left[0].multiply(right[1]), left[1].multiply(right[0]));
        }
        return DNumber.valueOf(NumberUtils.divide(this.toBigDecimal(), a.toBigDecimal()));
    }

    private static boolean isExact(DNumber n) { return n instanceof DInt || n instanceof DFraction; }

    private static BigInteger[] exact(DNumber n) {
        return n instanceof DFraction
                ? new BigInteger[]{((DFraction) n).numerator, ((DFraction) n).denominator}
                : new BigInteger[]{((DInt) n).num, BigInteger.ONE};
    }

    private DNumber add(BigInteger[] a, BigInteger[] b, boolean subtract, boolean multiply) {
        BigInteger numerator;
        BigInteger denominator;
        if (multiply)
            numerator = a[0].multiply(b[0]);
        else
            numerator = a[0].multiply(b[1]).add((subtract ? b[0].negate() : b[0]).multiply(a[1]));
        denominator = a[1].multiply(b[1]);
        return valueOf(numerator, denominator);
    }

    /**
     * sin运算
     *
     * @return 结果
     */
    public DNumber sin() {
        return DNumber.valueOf(NumberUtils.sin(this.toBigDecimal()));
    }

    /**
     * cos运算
     *
     * @return 结果
     */
    public DNumber cos() {
        return DNumber.valueOf(NumberUtils.cos(this.toBigDecimal()));
    }

    /**
     * tan运算
     *
     * @return 结果
     */
    public DNumber tan() {
        return DNumber.valueOf(NumberUtils.tan(this.toBigDecimal()));
    }

    /**
     * arctan运算
     *
     * @return 结果
     */
    public DNumber arctan() {
        return DNumber.valueOf(NumberUtils.arctan(this.toBigDecimal()));
    }

    /**
     * arcsin运算
     *
     * @return 结果
     */
    public DNumber arcsin() {
        return DNumber.valueOf(NumberUtils.arcsin(this.toBigDecimal()));
    }

    /**
     * arccos运算
     *
     * @return 结果
     */
    public DNumber arccos() {
        return DNumber.valueOf(NumberUtils.arccos(this.toBigDecimal()));
    }

    /**
     * tanh运算
     *
     * @return 结果
     */
    public DNumber tanh() {
        return DNumber.valueOf(NumberUtils.tanh(this.toBigDecimal()));
    }

    /**
     * sinh运算
     *
     * @return 结果
     */
    public DNumber sinh() {
        return DNumber.valueOf(NumberUtils.sinh(this.toBigDecimal()));
    }

    /**
     * cosh运算
     *
     * @return 结果
     */
    public DNumber cosh() {
        return DNumber.valueOf(NumberUtils.cosh(this.toBigDecimal()));
    }

    /**
     * arccosh运算
     *
     * @return 结果
     */
    public DNumber arccosh() {
        return DNumber.valueOf(NumberUtils.arccosh(this.toBigDecimal()));
    }

    /**
     * arctanh运算
     *
     * @return 结果
     */
    public DNumber arctanh() {
        return DNumber.valueOf(NumberUtils.arctanh(this.toBigDecimal()));
    }

    /**
     * arcsinh运算
     *
     * @return 结果
     */
    public DNumber arcsinh() {
        return DNumber.valueOf(NumberUtils.arcsinh(this.toBigDecimal()));
    }

    /**
     * sech运算
     *
     * @return 结果
     */
    public DNumber sech() {
        return DNumber.valueOf(NumberUtils.sech(this.toBigDecimal()));
    }

    /**
     * csch运算
     *
     * @return 结果
     */
    public DNumber csch() {
        return DNumber.valueOf(NumberUtils.csch(this.toBigDecimal()));
    }

    /**
     * coth运算
     *
     * @return 结果
     */
    public DNumber coth() {
        return DNumber.valueOf(NumberUtils.coth(this.toBigDecimal()));
    }

    /**
     * arcsech运算
     *
     * @return 结果
     */
    public DNumber arcsech() {
        return DNumber.valueOf(NumberUtils.arcsech(this.toBigDecimal()));
    }

    /**
     * arccsch运算
     *
     * @return 结果
     */
    public DNumber arccsch() {
        return DNumber.valueOf(NumberUtils.arccsch(this.toBigDecimal()));
    }

    /**
     * arccoth运算
     *
     * @return 结果
     */
    public DNumber arccoth() {
        return DNumber.valueOf(NumberUtils.arccoth(this.toBigDecimal()));
    }

    /**
     * sec运算
     *
     * @return 结果
     */
    public DNumber sec() {
        return DNumber.valueOf(NumberUtils.sec(this.toBigDecimal()));
    }

    /**
     * csc运算
     *
     * @return 结果
     */
    public DNumber csc() {
        return DNumber.valueOf(NumberUtils.csc(this.toBigDecimal()));
    }

    /**
     * cot运算
     *
     * @return 结果
     */
    public DNumber cot() {
        return DNumber.valueOf(NumberUtils.cot(this.toBigDecimal()));
    }

    /**
     * arcsec运算
     *
     * @return 结果
     */
    public DNumber arcsec() {
        return DNumber.valueOf(NumberUtils.arcsec(this.toBigDecimal()));
    }

    /**
     * arccsc运算
     *
     * @return 结果
     */
    public DNumber arccsc() {
        return DNumber.valueOf(NumberUtils.arccsc(this.toBigDecimal()));
    }

    /**
     * arccot运算
     *
     * @return 结果
     */
    public DNumber arccot() {
        return DNumber.valueOf(NumberUtils.arccot(this.toBigDecimal()));
    }

    /**
     * 向上取整
     *
     * @return 结果
     */
    public DNumber ceiling() {
        return DNumber.valueOf(this.toBigDecimal().setScale(0, RoundingMode.CEILING).toBigInteger());
    }

    /**
     * 向下取整
     *
     * @return 结果
     */
    public DNumber floor() {
        return DNumber.valueOf(this.toBigDecimal().setScale(0, RoundingMode.FLOOR).toBigInteger());
    }

    /**
     * 向0取整
     *
     * @return 结果
     */
    public DNumber truncate() {
        return DNumber.valueOf((this.toBigDecimal().signum() >= 0
                ? this.toBigDecimal().setScale(0, RoundingMode.FLOOR)
                : this.toBigDecimal().setScale(0, RoundingMode.CEILING)).toBigInteger());
    }

    /**
     * 四舍五入
     *
     * @return 结果
     */
    public DNumber round() {
        return DNumber.valueOf(this.toBigDecimal().setScale(0, RoundingMode.HALF_UP).toBigInteger());
    }

    /**
     * sqrt运算
     *
     * @return 结果
     */
    public DNumber sqrt() {
        if (this instanceof DFraction) {
            DFraction fraction = (DFraction) this;
            if (fraction.numerator.signum() >= 0) {
                BigInteger numeratorRoot = NumberUtils.sqrt(new BigDecimal(fraction.numerator)).toBigInteger();
                BigInteger denominatorRoot = NumberUtils.sqrt(new BigDecimal(fraction.denominator)).toBigInteger();
                if (numeratorRoot.multiply(numeratorRoot).equals(fraction.numerator)
                        && denominatorRoot.multiply(denominatorRoot).equals(fraction.denominator))
                    return DNumber.valueOf(numeratorRoot, denominatorRoot);
            }
        }
        return DNumber.valueOf(NumberUtils.sqrt(this.toBigDecimal()));
    }

    /**
     * cbrt运算
     *
     * @return 结果
     */
    public DNumber cbrt() {
        return DNumber.valueOf(NumberUtils.cbrt(this.toBigDecimal()));
    }

    /**
     * pow运算
     *
     * @return 结果
     */
    public DNumber pow(DNumber n) {
        if (n instanceof DFraction) {
            DFraction fraction = (DFraction) n;
            return DNumber.valueOf(NumberUtils.pow(this.toBigDecimal(), fraction.numerator, fraction.denominator));
        }
        return DNumber.valueOf(NumberUtils.pow(this.toBigDecimal(), n.toBigDecimal()));
    }

    /**
     * 绝对值
     *
     * @return 结果
     */
    public DNumber abs() {
        return DNumber.valueOf(this.toBigDecimal().abs());
    }

    /**
     * ln运算
     *
     * @return 结果
     */
    public DNumber ln() {
        return DNumber.valueOf(NumberUtils.ln(this.toBigDecimal()));
    }

    /**
     * log运算
     *
     * @param a 数值
     * @return 结果
     */
    public DNumber log(DNumber a) {
        return DNumber.valueOf(NumberUtils.log(this.toBigDecimal(), a.toBigDecimal()));
    }

    /**
     * arctan2运算
     *
     * @param x x
     * @return 结果
     */
    public DNumber arctan(DNumber x) {
        return DNumber.valueOf(NumberUtils.arctan2(this.toBigDecimal(), x.toBigDecimal()));
    }

    /**
     * exp运算
     *
     * @return 结果
     */
    public DNumber exp() {
        return DNumber.valueOf(NumberUtils.exp(this.toBigDecimal()));
    }

    /**
     * 取模运算
     *
     * @param a 模数
     * @return 结果
     */
    public DNumber mod(DNumber a) {
        return DNumber.valueOf(NumberUtils.mod(this.toBigDecimal(), a.toBigDecimal()));
    }

    /**
     * 取余运算
     *
     * @param a 除数
     * @return 结果
     */
    public DNumber rem(DNumber a) {
        return DNumber.valueOf(this.toBigDecimal().remainder(a.toBigDecimal()));
    }

    /**
     * 转换为BigInteger
     *
     * @return 结果
     */
    public abstract BigInteger toBigInteger();

    /**
     * 转换为BigDecimal
     *
     * @return 结果
     */
    public abstract BigDecimal toBigDecimal();

    @Override
    public int compareTo(DToken t) {
        return t instanceof DNumber ? this.toBigDecimal().compareTo(((DNumber) t).toBigDecimal()) : -1;
    }

    @Override
    protected String str() {
        return NumberUtils.plain(this.toBigDecimal());
    }

    @Override
    public int hashCode() {
        return this.toBigDecimal().stripTrailingZeros().hashCode();
    }
}
