package com.qcadoo.mes.productionCounting.xls.dto;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LaborTimeDetailsTest {

    @Test
    public void shouldRoundTripAllLaborTimeDetailsProperties() throws Exception {
        OrderBalanceTest.assertAllSettersAndGettersRoundTrip(new LaborTimeDetails());
    }

    @Test
    public void shouldAllowNegativeTimeDeviations() {
        // given
        LaborTimeDetails laborTimeDetails = new LaborTimeDetails();

        // when
        laborTimeDetails.setLaborTimeDeviation(-120);
        laborTimeDetails.setMachineTimeDeviation(-60);

        // then
        assertEquals(Integer.valueOf(-120), laborTimeDetails.getLaborTimeDeviation());
        assertEquals(Integer.valueOf(-60), laborTimeDetails.getMachineTimeDeviation());
    }
}
