package cyberrespond.service;

import cyberrespond.model.Insiden;
import cyberrespond.model.StatusInsiden;

public interface PengamatInsiden {

    void diperbarui(Insiden insiden, StatusInsiden lama, StatusInsiden baru, String pesan);
}
