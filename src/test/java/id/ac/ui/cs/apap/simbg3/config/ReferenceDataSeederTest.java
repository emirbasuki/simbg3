package id.ac.ui.cs.apap.simbg3.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import id.ac.ui.cs.apap.simbg3.model.Dapur;
import id.ac.ui.cs.apap.simbg3.model.Kurir;
import id.ac.ui.cs.apap.simbg3.repository.DapurRepository;
import id.ac.ui.cs.apap.simbg3.repository.KurirRepository;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ReferenceDataSeederTest {
    @Test void fillsMissingReferenceRowsWithoutDuplicatingExistingRows() throws Exception {
        DapurRepository kitchens = mock(DapurRepository.class);
        KurirRepository couriers = mock(KurirRepository.class);
        Set<String> kitchenIds = new HashSet<>(Set.of("DPR0001"));
        Set<String> courierIds = new HashSet<>(Set.of("KR0001"));
        when(kitchens.existsById(any())).thenAnswer(call -> kitchenIds.contains(call.getArgument(0)));
        when(couriers.existsById(any())).thenAnswer(call -> courierIds.contains(call.getArgument(0)));
        when(kitchens.save(any(Dapur.class))).thenAnswer(call -> {
            Dapur row = call.getArgument(0); kitchenIds.add(row.getId()); return row;
        });
        when(couriers.save(any(Kurir.class))).thenAnswer(call -> {
            Kurir row = call.getArgument(0); courierIds.add(row.getId()); return row;
        });
        var runner = new ReferenceDataSeeder().seedReferenceData(kitchens, couriers);

        runner.run(null);
        runner.run(null);

        verify(kitchens, times(4)).save(any(Dapur.class));
        verify(couriers, times(4)).save(any(Kurir.class));
        org.junit.jupiter.api.Assertions.assertEquals(5, kitchenIds.size());
        org.junit.jupiter.api.Assertions.assertEquals(5, courierIds.size());
    }
}
