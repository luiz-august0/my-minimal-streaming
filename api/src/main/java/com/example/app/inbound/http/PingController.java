package com.example.app.inbound.http;

import com.example.app.core.domain.usecase.ping.PingUC;
import com.example.app.core.dto.record.PingRecord;
import com.example.app.infra.constants.PrefixPathConstant;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
@Path(PrefixPathConstant.PREFIX_PATH + "/ping")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PingController {

    private final PingUC pingUC;

    @GET
    public PingRecord ping() {
        return pingUC.execute();
    }

}
