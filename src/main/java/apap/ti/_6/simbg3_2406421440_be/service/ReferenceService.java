package apap.ti._6.simbg3_2406421440_be.service;

import apap.ti._6.simbg3_2406421440_be.dto.DapurView;
import apap.ti._6.simbg3_2406421440_be.dto.KurirView;
import apap.ti._6.simbg3_2406421440_be.repository.DapurRepository;
import apap.ti._6.simbg3_2406421440_be.repository.KurirRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ReferenceService {
    private final DapurRepository dapurRepository;
    private final KurirRepository kurirRepository;

    public ReferenceService(DapurRepository dapurRepository, KurirRepository kurirRepository) {
        this.dapurRepository = dapurRepository;
        this.kurirRepository = kurirRepository;
    }

    @Transactional(readOnly = true)
    public List<DapurView> kitchens() {
        return dapurRepository.findAll().stream().map(DapurView::from).toList();
    }

    @Transactional(readOnly = true)
    public List<KurirView> couriers() {
        return kurirRepository.findAll().stream().map(KurirView::from).toList();
    }
}