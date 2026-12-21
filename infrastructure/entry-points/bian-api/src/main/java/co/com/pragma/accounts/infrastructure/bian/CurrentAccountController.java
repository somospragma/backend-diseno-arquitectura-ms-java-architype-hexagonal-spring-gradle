package co.com.pragma.accounts.infrastructure.bian;

import co.com.pragma.accounts.usecase.accounts.CreateAccountUseCase;
import co.com.pragma.accounts.usecase.accounts.GetAccountUseCase;
import co.com.pragma.accounts.usecase.accounts.PatchAccountUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entry point BIAN v14: Service Domain CurrentAccount, Control Record
 * CurrentAccountFacility. Expone SOLO las 4 operaciones oficiales del CR, bajo
 * el prefijo de montaje /bian/v14 (la ruta oficial es la parte posterior).
 * Delega en los casos de uso existentes; los errores salen en RFC 7807 por el
 * mismo ApiExceptionHandler del entry point REST.
 */
@RestController
@RequestMapping(CurrentAccountController.MOUNT_PREFIX)
@RequiredArgsConstructor
public class CurrentAccountController {

    /** Prefijo de montaje (no forma parte de la ruta oficial BIAN). */
    public static final String MOUNT_PREFIX = "/bian/v14";

    private final CreateAccountUseCase createAccountUseCase;
    private final GetAccountUseCase getAccountUseCase;
    private final PatchAccountUseCase patchAccountUseCase;
    private final BianAccountMapper mapper;

    @BianOperation("CurrentAccountFacility/Initiate")
    @PostMapping("/CurrentAccount/Initiate")
    public RetrieveCurrentAccountFacilityResponse initiate(
            @Valid @RequestBody InitiateCurrentAccountFacilityRequest request) {
        return mapper.toResponse(createAccountUseCase.execute(mapper.toCommand(request)));
    }

    @BianOperation("CurrentAccountFacility/Update")
    @PutMapping("/CurrentAccount/{currentaccountid}/Update")
    public RetrieveCurrentAccountFacilityResponse update(
            @PathVariable("currentaccountid") String currentAccountId,
            @Valid @RequestBody UpdateCurrentAccountFacilityRequest request) {
        return mapper.toResponse(
            patchAccountUseCase.execute(currentAccountId, mapper.toUpdateCommand(request)));
    }

    @BianOperation("CurrentAccountFacility/Control")
    @PutMapping("/CurrentAccount/{currentaccountid}/Control")
    public RetrieveCurrentAccountFacilityResponse control(
            @PathVariable("currentaccountid") String currentAccountId,
            @Valid @RequestBody ControlCurrentAccountFacilityRequest request) {
        return mapper.toResponse(
            patchAccountUseCase.execute(currentAccountId, mapper.toControlCommand(request)));
    }

    @BianOperation("CurrentAccountFacility/Retrieve")
    @GetMapping("/CurrentAccount/{currentaccountid}/Retrieve")
    public RetrieveCurrentAccountFacilityResponse retrieve(
            @PathVariable("currentaccountid") String currentAccountId) {
        return mapper.toResponse(getAccountUseCase.execute(currentAccountId));
    }
}
