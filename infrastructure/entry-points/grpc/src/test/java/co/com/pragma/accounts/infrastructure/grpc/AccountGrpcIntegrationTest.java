package co.com.pragma.accounts.infrastructure.grpc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import co.com.pragma.accounts.grpc.v1.AccountServiceGrpc;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.usecase.accounts.GetAccountUseCase;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Test de integracion gRPC de punta a punta usando un canal in-process (sin red
 * ni Docker): levanta el server con el use case mockeado y lo invoca a traves
 * del client adapter con stub bloqueante. Cubre unary (getAccount) y
 * server-streaming (listAccounts).
 */
class AccountGrpcIntegrationTest {

    private final GetAccountUseCase getAccountUseCase = mock(GetAccountUseCase.class);
    private Server server;
    private ManagedChannel channel;
    private AccountGrpcClientAdapter client;

    @BeforeEach
    void setUp() throws IOException {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).directExecutor()
            .addService(new AccountGrpcService(getAccountUseCase))
            .build().start();
        channel = InProcessChannelBuilder.forName(name).directExecutor().build();
        client = new AccountGrpcClientAdapter(AccountServiceGrpc.newBlockingStub(channel));
    }

    private static Account account(String id, String holder, AccountStatus status) {
        return Account.restore(AccountId.of(id), holder, null, "SAVINGS", null, status, null);
    }

    @AfterEach
    void tearDown() {
        channel.shutdownNow();
        server.shutdownNow();
    }

    @Test
    void unaryGetAccountShouldRoundTrip() {
        when(getAccountUseCase.execute("acc-1")).thenReturn(
            account("acc-1", "Ada", AccountStatus.ACTIVE));

        Account result = client.getAccount("acc-1");

        assertThat(result.getId().value()).isEqualTo("acc-1");
        assertThat(result.getHolderName()).isEqualTo("Ada");
        assertThat(result.getAccountType()).isEqualTo("SAVINGS");
        assertThat(result.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void serverStreamingListAccountsShouldRoundTrip() {
        when(getAccountUseCase.findAll(eq(0), anyInt())).thenReturn(List.of(
            account("acc-1", "Ada", AccountStatus.ACTIVE),
            account("acc-2", "Bob", null)));

        List<Account> result = client.listAccounts(10);

        assertThat(result).hasSize(2);
        assertThat(result.get(1).getStatus()).isNull();
    }
}
