package id.ac.ui.cs.apap.simbg3.service;

import id.ac.ui.cs.apap.simbg3.dto.DapurView;
import id.ac.ui.cs.apap.simbg3.dto.KurirView;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.KurirRepository;
import id.ac.ui.cs.apap.simbg3.security.Actor;
import id.ac.ui.cs.apap.simbg3.security.ActorContext;
import id.ac.ui.cs.apap.simbg3.security.DataScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.NoSuchElementException;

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
        Actor actor = ActorContext.require();
        return dapurRepository.findAll().stream()
                .filter(dapur -> "ADMIN".equals(actor.role()) || "KOORDINATOR_BGN".equals(actor.role())
                        || dapur.getId().equals(actor.dapurId()))
                .map(DapurView::from).toList();
    }

    @Transactional(readOnly = true)
    public DapurView kitchen(String id) {
        var dapur = dapurRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Dapur tidak ditemukan"));
        Actor actor = ActorContext.require();
        if (!id.equals(actor.dapurId()) && !List.of("ADMIN", "KOORDINATOR_BGN").contains(actor.role())) {
            throw DataScope.forbidden();
        }
        return DapurView.from(dapur);
    }

    @Transactional(readOnly = true)
    public List<KurirView> couriers() {
        return kurirRepository.findAll().stream().map(KurirView::from).toList();
    }
}
