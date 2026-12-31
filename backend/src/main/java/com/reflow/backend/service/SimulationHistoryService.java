package com.reflow.backend.service;

import com.reflow.backend.dto.SimulationDetailResponse;
import com.reflow.backend.dto.SimulationListResponse;
import com.reflow.backend.dto.SimulationRequest;
import com.reflow.backend.dto.SimulationResponse;
import com.reflow.backend.dto.SimulationSaveRequest;
import com.reflow.backend.entity.PlanType;
import com.reflow.backend.entity.ShortageReason;
import com.reflow.backend.entity.Simulation;
import com.reflow.backend.entity.SimulationAllocation;
import com.reflow.backend.entity.SimulationFacility;
import com.reflow.backend.exception.DuplicateRequestKeyException;
import com.reflow.backend.exception.InvalidSimulationException;
import com.reflow.backend.exception.SimulationNotFoundException;
import com.reflow.backend.repository.SimulationRepository;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// 반입안 비교 결과를 저장하고 다시 조회한다.
@Service
public class SimulationHistoryService {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_PAGE_SIZE = 100;

    private final SimulationService simulationService;
    private final SimulationRepository simulationRepository;
    private final TransactionTemplate transactionTemplate;

    public SimulationHistoryService(SimulationService simulationService,
                                    SimulationRepository simulationRepository,
                                    TransactionTemplate transactionTemplate) {
        this.simulationService = simulationService;
        this.simulationRepository = simulationRepository;
        this.transactionTemplate = transactionTemplate;
    }

    // 같은 request_key가 동시에 와도 DB의 UNIQUE 제약이 한 건만 저장되게 한다.
    // 중복 오류가 난 트랜잭션은 다시 쓸 수 없어, 저장과 기존 건 조회를 서로 다른 트랜잭션으로 나눈다.
    public SaveResult save(SimulationSaveRequest request) {
        Simulation simulation = createSimulation(request);
        try {
            transactionTemplate.executeWithoutResult(status -> simulationRepository.save(simulation));
            return new SaveResult(toDetail(simulation), true);
        } catch (DataIntegrityViolationException e) {
            return transactionTemplate.execute(status -> {
                // 같은 키가 없다면 중복이 아닌 다른 오류이므로 그대로 알린다.
                Simulation saved = simulationRepository.findByRequestKey(simulation.getRequestKey())
                        .orElseThrow(() -> e);
                if (!hasSameInput(saved, simulation)) {
                    throw new DuplicateRequestKeyException();
                }
                return new SaveResult(toDetail(saved), false);
            });
        }
    }

    @Transactional(readOnly = true)
    public SimulationListResponse getList(int page, int size) {
        if (page < 0) {
            throw new InvalidSimulationException("page는 0 이상이어야 합니다.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidSimulationException("size는 1 이상 100 이하여야 합니다.");
        }
        Page<Simulation> result = simulationRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new SimulationListResponse(result.map(this::toItem).getContent(),
                page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public SimulationDetailResponse getDetail(Long id) {
        return simulationRepository.findById(id)
                .map(this::toDetail)
                .orElseThrow(SimulationNotFoundException::new);
    }

    // ===== 저장할 Entity 만들기 =====

    private Simulation createSimulation(SimulationSaveRequest request) {
        String requestKey = checkRequestKey(request.getRequestKey());
        String title = checkTitle(request.getTitle());
        LocalDate targetMonth = checkTargetMonth(request.getTargetMonth());
        // 톤 값과 시설 정보는 compare()가 검사한다.
        SimulationResponse result = simulationService.compare(request);

        Simulation simulation = new Simulation(requestKey, title, targetMonth, toTon(request.getDemandTon()),
                LocalDateTime.now(KOREA).truncatedTo(ChronoUnit.MICROS));
        addFacility(simulation, "A", request.getFacilityA(), result);
        addFacility(simulation, "B", request.getFacilityB(), result);
        return simulation;
    }

    private void addFacility(Simulation simulation, String code, SimulationRequest.Facility input,
                             SimulationResponse result) {
        SimulationFacility facility = simulation.addFacility(code, toTon(input.getRemainingCapacityTon()),
                toTon(input.getContractRemainingTon()), input.getEligible());
        addAllocation(facility, PlanType.BASELINE, result.getBaseline());
        addAllocation(facility, PlanType.ALTERNATIVE, result.getAlternative());
    }

    // 안에 포함되지 않은 시설(기존안의 B)은 저장하지 않는다.
    private void addAllocation(SimulationFacility facility, PlanType planType, SimulationResponse.Plan plan) {
        String code = facility.getFacilityCode();
        List<String> reasons = plan.getUnallocatedReasons().stream()
                .filter(reason -> reason.getFacility().equals(code))
                .map(SimulationResponse.Reason::getCode)
                .toList();
        plan.getAllocations().stream()
                .filter(allocation -> allocation.getFacility().equals(code))
                .forEach(allocation -> facility.addAllocation(
                        planType, toTon(allocation.getAllocatedTon()), toShortageReason(reasons)));
    }

    private ShortageReason toShortageReason(List<String> codes) {
        if (codes.isEmpty()) {
            return null;
        }
        // 사유가 두 개인 경우는 용량과 계약 한도가 같을 때뿐이다.
        return codes.size() == 2
                ? ShortageReason.CAPACITY_AND_CONTRACT_SHORTAGE
                : ShortageReason.valueOf(codes.get(0));
    }

    // DB 컬럼과 같은 소수 둘째 자리로 맞춘다. 셋째 자리 이상은 compare()에서 이미 거부했다.
    // 0e-999999999 같은 0은 자릿수를 바꾸는 계산이 지나치게 커지므로 새 0으로 바꾼다.
    private BigDecimal toTon(BigDecimal value) {
        return (value.signum() == 0 ? BigDecimal.ZERO : value).setScale(2);
    }

    // ===== 입력 검증 =====

    private String checkRequestKey(String value) {
        if (value == null || !value.matches("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")) {
            throw new InvalidSimulationException("요청 키는 UUID 형식이어야 합니다.");
        }
        return value.toLowerCase(Locale.ROOT);
    }

    private String checkTitle(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidSimulationException("제목을 입력해 주세요.");
        }
        String title = value.strip();
        if (title.codePointCount(0, title.length()) > MAX_TITLE_LENGTH) {
            throw new InvalidSimulationException("제목은 100자 이하여야 합니다.");
        }
        return title;
    }

    private LocalDate checkTargetMonth(String value) {
        if (value == null || !value.matches("20[0-9]{2}-(0[1-9]|1[0-2])")) {
            throw new InvalidSimulationException("대상 월은 2026-12 형식으로 입력해 주세요.");
        }
        return YearMonth.parse(value).atDay(1);
    }

    // 톤 값은 모두 소수 둘째 자리로 맞춰 저장하므로 equals로 비교할 수 있다.
    private boolean hasSameInput(Simulation saved, Simulation requested) {
        return saved.getTitle().equals(requested.getTitle())
                && saved.getTargetMonth().equals(requested.getTargetMonth())
                && saved.getDemandTon().equals(requested.getDemandTon())
                && hasSameInput(saved.getFacility("A"), requested.getFacility("A"))
                && hasSameInput(saved.getFacility("B"), requested.getFacility("B"));
    }

    private boolean hasSameInput(SimulationFacility saved, SimulationFacility requested) {
        return saved.getRemainingCapacityTon().equals(requested.getRemainingCapacityTon())
                && saved.getContractRemainingTon().equals(requested.getContractRemainingTon())
                && saved.isEligible() == requested.isEligible();
    }

    // ===== 응답 만들기 =====

    private SimulationListResponse.Item toItem(Simulation simulation) {
        return new SimulationListResponse.Item(simulation.getId(), simulation.getTitle(),
                toMonth(simulation), simulation.getDemandTon(),
                toPlan(simulation, PlanType.BASELINE).getUnallocatedTon(),
                toPlan(simulation, PlanType.ALTERNATIVE).getUnallocatedTon(),
                simulation.getCreatedAt());
    }

    private SimulationDetailResponse toDetail(Simulation simulation) {
        SimulationResponse result = new SimulationResponse(simulation.getDemandTon(), "ton",
                toPlan(simulation, PlanType.BASELINE), toPlan(simulation, PlanType.ALTERNATIVE));
        return new SimulationDetailResponse(simulation.getId(), simulation.getTitle(),
                toMonth(simulation), simulation.getCreatedAt(),
                toFacility(simulation.getFacility("A")), toFacility(simulation.getFacility("B")), result);
    }

    private String toMonth(Simulation simulation) {
        return YearMonth.from(simulation.getTargetMonth()).toString();
    }

    private SimulationDetailResponse.Facility toFacility(SimulationFacility facility) {
        return new SimulationDetailResponse.Facility(facility.getRemainingCapacityTon(),
                facility.getContractRemainingTon(), facility.isEligible());
    }

    // 다시 계산하지 않고 저장된 배정량으로 만든다. 배정 규칙이 바뀌어도 당시 결과가 유지된다.
    private SimulationResponse.Plan toPlan(Simulation simulation, PlanType planType) {
        List<SimulationResponse.Allocation> allocations = new ArrayList<>();
        List<SimulationResponse.Reason> reasons = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO.setScale(2);

        for (SimulationFacility facility : simulation.getFacilities()) {
            for (SimulationAllocation allocation : facility.getAllocations()) {
                if (allocation.getPlanType() != planType) {
                    continue;
                }
                String code = facility.getFacilityCode();
                allocations.add(new SimulationResponse.Allocation(code, allocation.getAllocatedTon()));
                addReasons(code, allocation.getShortageReason(), reasons);
                total = total.add(allocation.getAllocatedTon());
            }
        }
        return new SimulationResponse.Plan(allocations, total, simulation.getDemandTon().subtract(total), reasons);
    }

    private void addReasons(String code, ShortageReason reason, List<SimulationResponse.Reason> reasons) {
        if (reason == ShortageReason.CAPACITY_AND_CONTRACT_SHORTAGE) {
            reasons.add(SimulationResponse.Reason.of(code, ShortageReason.CAPACITY_SHORTAGE));
            reasons.add(SimulationResponse.Reason.of(code, ShortageReason.CONTRACT_SHORTAGE));
        } else if (reason != null) {
            reasons.add(SimulationResponse.Reason.of(code, reason));
        }
    }

    // created가 false면 이미 저장된 같은 요청을 돌려준 것이다.
    @Getter
    @AllArgsConstructor
    public static class SaveResult {

        private SimulationDetailResponse simulation;

        private boolean created;
    }
}
