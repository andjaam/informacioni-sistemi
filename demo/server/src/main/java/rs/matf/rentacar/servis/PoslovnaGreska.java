package rs.matf.rentacar.servis;

/** Prekršeno je poslovno pravilo. Poruka se prikazuje zaposlenom. */
public class PoslovnaGreska extends RuntimeException {
    public PoslovnaGreska(String poruka) {
        super(poruka);
    }

    static void proveri(boolean uslov, String poruka) {
        if (!uslov) {
            throw new PoslovnaGreska(poruka);
        }
    }
}
