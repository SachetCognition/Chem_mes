package com.qcadoo.mes.productionCounting.xls.dto;

import org.junit.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Date;

import static org.junit.Assert.assertEquals;

public class OrderBalanceTest {

    static void assertAllSettersAndGettersRoundTrip(final Object bean) throws Exception {
        int checkedProperties = 0;

        for (Method setter : bean.getClass().getMethods()) {
            if (!setter.getName().startsWith("set") || setter.getParameterTypes().length != 1) {
                continue;
            }

            String property = setter.getName().substring(3);
            Class<?> type = setter.getParameterTypes()[0];
            Object value = sampleValue(type, checkedProperties);

            if (value == null) {
                continue;
            }

            Method getter = bean.getClass().getMethod("get" + property);

            setter.invoke(bean, value);
            assertEquals("property " + property, value, getter.invoke(bean));
            checkedProperties++;
        }

        if (checkedProperties == 0) {
            throw new AssertionError("no properties were checked");
        }
    }

    private static Object sampleValue(final Class<?> type, final int seed) {
        if (BigDecimal.class.equals(type)) {
            return BigDecimal.valueOf(seed + 1L, 2);
        } else if (String.class.equals(type)) {
            return "value" + seed;
        } else if (Long.class.equals(type)) {
            return Long.valueOf(seed + 100L);
        } else if (Integer.class.equals(type)) {
            return Integer.valueOf(seed + 10);
        } else if (Date.class.equals(type)) {
            return new Date(1000L * (seed + 1));
        }
        return null;
    }

    @Test
    public void shouldRoundTripAllOrderBalanceProperties() throws Exception {
        assertAllSettersAndGettersRoundTrip(new OrderBalance());
    }

    @Test
    public void shouldKeepBigDecimalScaleAndSign() {
        // given
        OrderBalance orderBalance = new OrderBalance();
        BigDecimal negativeDeviation = new BigDecimal("-42.5000");

        // when
        orderBalance.setDeviation(negativeDeviation);
        orderBalance.setMaterialCostsDeviation(BigDecimal.ZERO);

        // then
        assertEquals(negativeDeviation, orderBalance.getDeviation());
        assertEquals(BigDecimal.ZERO, orderBalance.getMaterialCostsDeviation());
    }
}
