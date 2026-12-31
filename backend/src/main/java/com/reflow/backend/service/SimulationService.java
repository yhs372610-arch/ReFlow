package com.reflow.backend.service;

import com.reflow.backend.dto.SimulationRequest;
import com.reflow.backend.dto.SimulationResponse;
import com.reflow.backend.entity.ShortageReason;
import com.reflow.backend.exception.InvalidSimulationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// 가상 반입안 비교. 정해진 순서대로 배정하는 규칙 기반 계산이며 최적화가 아니다.
@Service
public class SimulationService {

    private static final BigDecimal MAX_TON = new BigDecimal("1000000");

    public SimulationResponse compare(SimulationRequest request) {
        validate(request);

        BigDecimal demand = simplifyZero(request.getDemandTon());
        SimulationRequest.Facility a = request.getFacilityA();
        SimulationRequest.Facility b = request.getFacilityB();

        // 기존안: A만 사용
        List<SimulationResponse.Allocation> baselineAllocations = new ArrayList<>();
        List<SimulationResponse.Reason> baselineReasons = new ArrayList<>();
        BigDecimal baselineLeft = allocate("A", a, demand, baselineAllocations, baselineReasons);

        // 대안: A에 먼저 배정하고 남은 양을 B에 배정
        List<SimulationResponse.Allocation> alternativeAllocations = new ArrayList<>();
        List<SimulationResponse.Reason> alternativeReasons = new ArrayList<>();
        BigDecimal alternativeLeft = allocate("A", a, demand, alternativeAllocations, alternativeReasons);
        alternativeLeft = allocate("B", b, alternativeLeft, alternativeAllocations, alternativeReasons);

        return new SimulationResponse(demand, "ton",
                createPlan(demand, baselineLeft, baselineAllocations, baselineReasons),
                createPlan(demand, alternativeLeft, alternativeAllocations, alternativeReasons));
    }

    // 시설 한 곳에 배정하고, 배정하지 못하고 남은 양을 돌려준다.
    private BigDecimal allocate(String name, SimulationRequest.Facility facility, BigDecimal demand,
                                List<SimulationResponse.Allocation> allocations,
                                List<SimulationResponse.Reason> reasons) {
        BigDecimal capacity = simplifyZero(facility.getRemainingCapacityTon());
        BigDecimal contract = simplifyZero(facility.getContractRemainingTon());

        // 자격이 확인된 시설에만 min(잔여 수요, 잔여용량, 계약 잔여량)을 배정한다.
        BigDecimal allocated = BigDecimal.ZERO;
        if (facility.getEligible()) {
            allocated = demand.min(capacity).min(contract);
        }
        allocations.add(new SimulationResponse.Allocation(name, allocated));

        BigDecimal left = demand.subtract(allocated);
        if (left.signum() > 0) {
            addReasons(name, facility, reasons);
        }
        return left;
    }

    // 0e-999999999처럼 지수가 큰 0은 뺄셈할 때 자릿수를 맞추다 ArithmeticException이 나므로 0으로 바꾼다.
    private BigDecimal simplifyZero(BigDecimal value) {
        return value.signum() == 0 ? BigDecimal.ZERO : value;
    }

    // 이 시설이 더 받지 못한 이유. 두 한도가 같으면 둘 다 원인이므로 모두 기록한다.
    private void addReasons(String name, SimulationRequest.Facility facility,
                            List<SimulationResponse.Reason> reasons) {
        if (!facility.getEligible()) {
            reasons.add(SimulationResponse.Reason.of(name, ShortageReason.NOT_ELIGIBLE));
            return;
        }

        int compared = facility.getRemainingCapacityTon().compareTo(facility.getContractRemainingTon());
        if (compared <= 0) {
            reasons.add(SimulationResponse.Reason.of(name, ShortageReason.CAPACITY_SHORTAGE));
        }
        if (compared >= 0) {
            reasons.add(SimulationResponse.Reason.of(name, ShortageReason.CONTRACT_SHORTAGE));
        }
    }

    private SimulationResponse.Plan createPlan(BigDecimal demand, BigDecimal left,
                                               List<SimulationResponse.Allocation> allocations,
                                               List<SimulationResponse.Reason> reasons) {
        // 모두 배정했다면 A가 부족해 B로 넘어갔더라도 미배정 사유는 없다.
        List<SimulationResponse.Reason> finalReasons = left.signum() > 0 ? reasons : List.of();
        return new SimulationResponse.Plan(allocations, demand.subtract(left), left, finalReasons);
    }

    private void validate(SimulationRequest request) {
        checkTon("월간 소각 대상량", request.getDemandTon());
        checkFacility("시설 A", request.getFacilityA());
        checkFacility("시설 B", request.getFacilityB());
    }

    private void checkFacility(String label, SimulationRequest.Facility facility) {
        if (facility == null) {
            throw new InvalidSimulationException(label + " 정보를 입력해 주세요.");
        }
        checkTon(label + " 잔여용량", facility.getRemainingCapacityTon());
        checkTon(label + " 계약 잔여", facility.getContractRemainingTon());
        // 자격 정보가 없을 때 확인된 것으로 간주하지 않는다.
        if (facility.getEligible() == null) {
            throw new InvalidSimulationException(label + " 반입 자격을 선택해 주세요.");
        }
    }

    private void checkTon(String label, BigDecimal value) {
        if (value == null) {
            throw new InvalidSimulationException(label + " 값을 입력해 주세요.");
        }
        if (value.signum() < 0) {
            throw new InvalidSimulationException(label + " 값은 0 이상이어야 합니다.");
        }
        if (value.compareTo(MAX_TON) > 0) {
            throw new InvalidSimulationException(label + " 값은 1,000,000톤 이하여야 합니다.");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new InvalidSimulationException(label + " 값은 소수점 둘째 자리까지 입력할 수 있습니다.");
        }
    }
}
