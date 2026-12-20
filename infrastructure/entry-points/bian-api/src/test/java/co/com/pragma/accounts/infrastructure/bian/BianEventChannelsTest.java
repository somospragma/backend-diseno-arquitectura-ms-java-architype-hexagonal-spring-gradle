package co.com.pragma.accounts.infrastructure.bian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.com.pragma.accounts.model.accounts.account.event.AccountDeleted;
import co.com.pragma.accounts.model.accounts.account.event.AccountOpened;
import co.com.pragma.accounts.model.accounts.account.event.AccountUpdated;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BianEventChannelsTest {

    @Test
    void shouldMapOpenedAndUpdatedToOfficialChannels() {
        assertEquals(Optional.of("CurrentAccountFacility/Created"),
            BianEventChannels.channelFor(AccountOpened.of("acc-1")));
        assertEquals(Optional.of("CurrentAccountFacility/Updated"),
            BianEventChannels.channelFor(AccountUpdated.of("acc-1")));
    }

    @Test
    void shouldNotMapDeletedBecauseCrHasNoChannelForIt() {
        assertTrue(BianEventChannels.channelFor(AccountDeleted.of("acc-1")).isEmpty());
    }
}
