package ma.emsi.banque;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Component
@Path("/banque")
@Produces({MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML})
public class CompteRestJaxRSAPI {
    private final CompteRepository comptes;

    public CompteRestJaxRSAPI(CompteRepository comptes) {
        this.comptes = comptes;
    }

    @GET
    @Path("/comptes")
    public List<Compte> getComptes() {
        return comptes.findAll();
    }

    @GET
    @Path("/comptes/{id}")
    public Compte getCompte(@PathParam("id") Long id) {
        return comptes.findById(id).orElseThrow(NotFoundException::new);
    }

    @POST
    @Path("/comptes")
    @Consumes({MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML})
    public Compte addCompte(Compte compte) {
        verifier(compte);
        compte.setId(null);
        return comptes.save(compte);
    }

    @PUT
    @Path("/comptes/{id}")
    @Consumes({MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML})
    @Transactional
    public Compte updateCompte(@PathParam("id") Long id, Compte compte) {
        Compte cible = getCompte(id);
        verifier(compte);
        cible.setSolde(compte.getSolde());
        cible.setDateCreation(compte.getDateCreation());
        cible.setType(compte.getType());
        return comptes.save(cible);
    }

    @DELETE
    @Path("/comptes/{id}")
    @Transactional
    public void deleteCompte(@PathParam("id") Long id) {
        getCompte(id);
        comptes.deleteById(id);
    }

    private static void verifier(Compte compte) {
        if (compte == null || compte.getType() == null || compte.getDateCreation() == null
                || !Double.isFinite(compte.getSolde())) {
            throw new BadRequestException();
        }
    }
}
