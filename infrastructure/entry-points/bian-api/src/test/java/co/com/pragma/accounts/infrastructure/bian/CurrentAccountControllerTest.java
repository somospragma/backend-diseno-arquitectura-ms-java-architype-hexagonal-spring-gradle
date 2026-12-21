package co.com.pragma.accounts.infrastructure.bian;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.com.pragma.accounts.infrastructure.entrypoint.ApiExceptionHandler;
import co.com.pragma.accounts.model.accounts.AccountCommand;
import co.com.pragma.accounts.model.accounts.AccountNotFoundException;
import co.com.pragma.accounts.model.accounts.AccountPatchCommand;
import co.com.pragma.accounts.model.accounts.account.Account;
import co.com.pragma.accounts.model.accounts.account.AccountId;
import co.com.pragma.accounts.model.accounts.account.AccountStatus;
import co.com.pragma.accounts.model.accounts.account.EmailAddress;
import co.com.pragma.accounts.model.accounts.account.Money;
import co.com.pragma.accounts.usecase.accounts.CreateAccountUseCase;
import co.com.pragma.accounts.usecase.accounts.GetAccountUseCase;
import co.com.pragma.accounts.usecase.accounts.PatchAccountUseCase;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest
@Import({CurrentAccountController.class, BianAccountMapperImpl.class, ApiExceptionHandler.class})
class CurrentAccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateAccountUseCase createAccountUseCase;

    @MockitoBean
    private GetAccountUseCase getAccountUseCase;

    @MockitoBean
    private PatchAccountUseCase patchAccountUseCase;

    private Account account(AccountStatus status) {
        return Account.restore(AccountId.of("acc-1"), "Jane Doe", EmailAddress.of("jane@example.com"),
            "StandardCurrentAccount", Money.of(BigDecimal.TEN), status, LocalDateTime.now());
    }

    @Test
    void initiateShouldOpenAccountAndReturnFacility() throws Exception {
        when(createAccountUseCase.execute(any(AccountCommand.class))).thenReturn(account(AccountStatus.ACTIVE));

        mockMvc.perform(post("/bian/v14/CurrentAccount/Initiate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"CurrentAccountNumber":{"Name":"Jane Doe"},
                     "CustomerReference":{"ItemInventoryType":"jane@example.com"},
                     "AccountType":{"Currentaccounttypevalues":"StandardCurrentAccount"}}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.CurrentAccountNumber.Account").value("acc-1"))
            .andExpect(jsonPath("$.CurrentAccountNumber.Name").value("Jane Doe"))
            .andExpect(jsonPath("$.CustomerReference.ItemInventoryType").value("****@example.com"))
            .andExpect(jsonPath("$.AccountType.Currentaccounttypevalues").value("StandardCurrentAccount"))
            .andExpect(jsonPath("$.AccountStatus.Accountstatustypevalues").value("Enabled"));
        verify(createAccountUseCase).execute(
            new AccountCommand("Jane Doe", "jane@example.com", "StandardCurrentAccount", BigDecimal.ZERO));
    }

    @Test
    void initiateShouldReturn400ProblemWhenRequiredPartsAreMissing() throws Exception {
        mockMvc.perform(post("/bian/v14/CurrentAccount/Initiate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"CurrentAccountNumber\":{\"Name\":\"Jane\"}}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("ACC-400-001"));
    }

    @Test
    void updateShouldApplyPartialChanges() throws Exception {
        when(patchAccountUseCase.execute(eq("acc-1"), any(AccountPatchCommand.class)))
            .thenReturn(account(AccountStatus.ACTIVE));

        mockMvc.perform(put("/bian/v14/CurrentAccount/{currentaccountid}/Update", "acc-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"CurrentAccountNumber\":{\"Name\":\"Jane Doe\"}}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.CurrentAccountNumber.Name").value("Jane Doe"));
        verify(patchAccountUseCase).execute("acc-1", new AccountPatchCommand("Jane Doe", null, null, null, null));
    }

    @Test
    void controlShouldChangeStatus() throws Exception {
        when(patchAccountUseCase.execute(eq("acc-1"), any(AccountPatchCommand.class)))
            .thenReturn(account(AccountStatus.FROZEN));

        mockMvc.perform(put("/bian/v14/CurrentAccount/{currentaccountid}/Control", "acc-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"AccountStatus\":{\"Accountstatustypevalues\":\"Pending\"}}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.AccountStatus.Accountstatustypevalues").value("Pending"));
        verify(patchAccountUseCase).execute("acc-1", new AccountPatchCommand(null, null, null, null, "FROZEN"));
    }

    @Test
    void controlShouldRejectUnsupportedStatusWith400() throws Exception {
        mockMvc.perform(put("/bian/v14/CurrentAccount/{currentaccountid}/Control", "acc-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"AccountStatus\":{\"Accountstatustypevalues\":\"Proforma\"}}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("ACC-400-001"));
    }

    @Test
    void retrieveShouldReturnFacility() throws Exception {
        when(getAccountUseCase.execute("acc-1")).thenReturn(account(AccountStatus.CLOSED));

        mockMvc.perform(get("/bian/v14/CurrentAccount/{currentaccountid}/Retrieve", "acc-1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.CurrentAccountNumber.Account").value("acc-1"))
            .andExpect(jsonPath("$.AccountStatus.Accountstatustypevalues").value("Deleted"));
    }

    @Test
    void retrieveShouldReturn404ProblemWhenMissing() throws Exception {
        when(getAccountUseCase.execute("missing")).thenThrow(new AccountNotFoundException("missing"));

        mockMvc.perform(get("/bian/v14/CurrentAccount/{currentaccountid}/Retrieve", "missing"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("ACC-404-001"));
    }
}
