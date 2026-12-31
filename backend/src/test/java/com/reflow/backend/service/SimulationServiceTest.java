package com.reflow.backend.service;

import com.reflow.backend.dto.SimulationRequest;
import com.reflow.backend.dto.SimulationResponse;
import com.reflow.backend.exception.InvalidSimulationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// PRD 6장의 수락 테스트와 입력 오류를 확인한다. 모든 값은 가상 데이터다.
class SimulationServiceTest {

    private final SimulationService service = new SimulationService();

    @Test
    void 기존안은_A만_사용해_80톤_배정_20톤_미배정() {
        SimulationResponse.Plan plan = service.compare(request("100", "10", true)).getBaseline();

        checkTotals(plan, "80", "20");
        assertThat(plan.getAllocations()).hasSize(1);
        assertThat(codes(plan)).containsExactly("A:CAPACITY_SHORTAGE");
    }

    @Test
    void B_자격확인_계약잔여_10이면_90톤_배정_10톤_미배정() {
        SimulationResponse.Plan plan = service.compare(request("100", "10", true)).getAlternative();

        checkTotals(plan, "90", "10");
        assertThat(codes(plan)).containsExactly("A:CAPACITY_SHORTAGE", "B:CONTRACT_SHORTAGE");
    }

    @Test
    void B_자격_미확인이면_80톤_배정_20톤_미배정() {
        SimulationResponse.Plan plan = service.compare(request("100", "30", false)).getAlternative();

        checkTotals(plan, "80", "20");
        assertThat(plan.getAllocations().get(1).getAllocatedTon()).isEqualByComparingTo("0");
        assertThat(codes(plan)).containsExactly("A:CAPACITY_SHORTAGE", "B:NOT_ELIGIBLE");
    }

    @Test
    void B_자격확인_계약잔여_30이면_100톤_모두_배정() {
        SimulationResponse.Plan plan = service.compare(request("100", "30", true)).getAlternative();

        checkTotals(plan, "100", "0");
        assertThat(plan.getAllocations().get(1).getAllocatedTon()).isEqualByComparingTo("20");
        // A가 부족했지만 B가 나머지를 모두 받았으므로 미배정 사유가 없다.
        assertThat(plan.getUnallocatedReasons()).isEmpty();
    }

    @Test
    void 요청량이_0톤이면_배정과_미배정_모두_0톤() {
        SimulationResponse response = service.compare(request("0", "10", false));

        checkTotals(response.getBaseline(), "0", "0");
        checkTotals(response.getAlternative(), "0", "0");
        assertThat(response.getAlternative().getUnallocatedReasons()).isEmpty();
    }

    @Test
    void 용량과_계약_한도가_같으면_두_사유를_모두_표시() {
        SimulationRequest request = request("100", "10", true);
        request.getFacilityA().setContractRemainingTon(new BigDecimal("80"));

        assertThat(codes(service.compare(request).getBaseline()))
                .containsExactly("A:CAPACITY_SHORTAGE", "A:CONTRACT_SHORTAGE");
    }

    @Test
    void 소수_입력도_배정량과_미배정량의_합이_요청량과_같다() {
        SimulationResponse response = service.compare(request("100.1", "10.07", true));
        SimulationResponse.Plan plan = response.getAlternative();

        checkTotals(plan, "90.07", "10.03");
        assertThat(plan.getTotalAllocatedTon().add(plan.getUnallocatedTon())).isEqualByComparingTo("100.1");
    }

    @Test
    void 잘못된_톤_입력은_거부한다() {
        checkInvalid(request("-1", "10", true), "월간 소각 대상량 값은 0 이상이어야 합니다.");
        checkInvalid(request("100", "-0.01", true), "시설 B 계약 잔여 값은 0 이상이어야 합니다.");
        checkInvalid(request("1000000.01", "10", true), "월간 소각 대상량 값은 1,000,000톤 이하여야 합니다.");
        checkInvalid(request("1e999999", "10", true), "월간 소각 대상량 값은 1,000,000톤 이하여야 합니다.");
        checkInvalid(request("1.001", "10", true), "월간 소각 대상량 값은 소수점 둘째 자리까지 입력할 수 있습니다.");
    }

    @Test
    void 빠진_입력은_거부한다() {
        SimulationRequest noDemand = request("100", "10", true);
        noDemand.setDemandTon(null);
        checkInvalid(noDemand, "월간 소각 대상량 값을 입력해 주세요.");

        SimulationRequest noFacility = request("100", "10", true);
        noFacility.setFacilityB(null);
        checkInvalid(noFacility, "시설 B 정보를 입력해 주세요.");

        checkInvalid(request("100", "10", null), "시설 B 반입 자격을 선택해 주세요.");
    }

    // 시설 A: 잔여용량 80, 계약 잔여 100(80 이상), 자격 확인 / 시설 B: 잔여용량 30
    private SimulationRequest request(String demand, String contractB, Boolean eligibleB) {
        SimulationRequest request = new SimulationRequest();
        request.setDemandTon(new BigDecimal(demand));
        request.setFacilityA(facility("80", "100", true));
        request.setFacilityB(facility("30", contractB, eligibleB));
        return request;
    }

    private SimulationRequest.Facility facility(String capacity, String contract, Boolean eligible) {
        SimulationRequest.Facility facility = new SimulationRequest.Facility();
        facility.setRemainingCapacityTon(new BigDecimal(capacity));
        facility.setContractRemainingTon(new BigDecimal(contract));
        facility.setEligible(eligible);
        return facility;
    }

    private void checkTotals(SimulationResponse.Plan plan, String allocated, String unallocated) {
        assertThat(plan.getTotalAllocatedTon()).isEqualByComparingTo(allocated);
        assertThat(plan.getUnallocatedTon()).isEqualByComparingTo(unallocated);
    }

    private List<String> codes(SimulationResponse.Plan plan) {
        return plan.getUnallocatedReasons().stream()
                .map(reason -> reason.getFacility() + ":" + reason.getCode())
                .toList();
    }

    private void checkInvalid(SimulationRequest request, String message) {
        assertThatThrownBy(() -> service.compare(request))
                .isInstanceOf(InvalidSimulationException.class)
                .hasMessage(message);
    }
}
