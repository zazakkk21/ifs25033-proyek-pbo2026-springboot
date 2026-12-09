package org.delcom.ifs25033springbootkepanitiaan.config;

import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Acara;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.KategoriItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.RundownItem;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.Seksi;
import org.delcom.ifs25033springbootkepanitiaan.domain.entity.User;
import org.delcom.ifs25033springbootkepanitiaan.domain.exception.DomainException;
import org.delcom.ifs25033springbootkepanitiaan.domain.repository.IUserRepository;
import org.delcom.ifs25033springbootkepanitiaan.usecase.AcaraUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.RundownUseCase;
import org.delcom.ifs25033springbootkepanitiaan.usecase.SeksiUseCase;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Mengisi data contoh sekali saat belum ada acara.
 */
public class DataSeeder implements ApplicationRunner {
    private static final List<SampleEvent> SAMPLE_EVENTS = List.of(
            new SampleEvent(
                    3,
                    "Seminar Nasional Inovasi Digital",
                    "Auditorium Universitas",
                    "Seminar mahasiswa tentang teknologi digital dan dampaknya bagi masyarakat.",
                    List.of(
                            new SeedSection("Acara", "Nadia Putri", "Mengatur susunan acara dan pembawa acara."),
                            new SeedSection("Perlengkapan", "Rizky Pratama", "Menyiapkan panggung dan perangkat teknis.")
                    ),
                    List.of(
                            new SeedItem(KategoriItem.PERSIAPAN, "Pemeriksaan tata suara", "Uji mikrofon dan pengeras suara.", 1, LocalTime.of(7, 0), LocalTime.of(7, 30), true),
                            new SeedItem(KategoriItem.RUNDOWN, "Registrasi peserta", "Penerimaan dan pencatatan peserta.", 0, LocalTime.of(8, 0), LocalTime.of(8, 30), true),
                            new SeedItem(KategoriItem.RUNDOWN, "Pembukaan seminar", "Sambutan panitia dan pimpinan kampus.", 0, LocalTime.of(8, 30), LocalTime.of(9, 0), false),
                            new SeedItem(KategoriItem.RUNDOWN, "Sesi keynote", "Pemaparan utama oleh pembicara tamu.", 0, LocalTime.of(9, 0), LocalTime.of(10, 0), false),
                            new SeedItem(KategoriItem.PERSIAPAN, "Konfirmasi pembicara", "Pastikan materi dan kebutuhan pembicara.", null, null, null, false)
                    )
            ),
            new SampleEvent(
                    20,
                    "Festival Seni dan Budaya Kampus",
                    "Lapangan Utama",
                    "Pentas seni, bazar mahasiswa, dan pertunjukan budaya dari berbagai daerah.",
                    List.of(
                            new SeedSection("Panggung", "Dimas Saputra", "Mengatur penampil dan jadwal panggung."),
                            new SeedSection("Konsumsi", "Aulia Rahma", "Menyiapkan konsumsi panitia dan tamu."),
                            new SeedSection("Publikasi", "Salsa Maharani", "Menyebarkan informasi festival.")
                    ),
                    List.of(
                            new SeedItem(KategoriItem.PERSIAPAN, "Pemasangan dekorasi", "Menata area panggung dan bazar.", 0, null, null, true),
                            new SeedItem(KategoriItem.PERSIAPAN, "Distribusi kupon konsumsi", "Membagikan kupon kepada pengisi acara.", 1, LocalTime.of(14, 0), LocalTime.of(14, 30), false),
                            new SeedItem(KategoriItem.RUNDOWN, "Pembukaan festival", "Pembukaan oleh ketua panitia.", 0, LocalTime.of(15, 0), LocalTime.of(15, 15), false),
                            new SeedItem(KategoriItem.RUNDOWN, "Penampilan musik", "Pertunjukan band mahasiswa.", 0, LocalTime.of(15, 15), LocalTime.of(16, 0), false),
                            new SeedItem(KategoriItem.RUNDOWN, "Pertunjukan tari daerah", "Pentas tari oleh unit kegiatan mahasiswa.", 0, LocalTime.of(16, 0), LocalTime.of(16, 30), false)
                    )
            ),
            new SampleEvent(
                    45,
                    "Pekan Olahraga Antarprogram Studi",
                    "Kompleks Olahraga Kampus",
                    "Kompetisi persahabatan untuk mempererat hubungan antarprogram studi.",
                    List.of(
                            new SeedSection("Pertandingan", "Fajar Hidayat", "Mengatur jadwal dan wasit pertandingan."),
                            new SeedSection("Kesehatan", "Intan Permata", "Menyiapkan pos pertolongan pertama.")
                    ),
                    List.of(
                            new SeedItem(KategoriItem.PERSIAPAN, "Pengecekan lapangan", "Pastikan lapangan dan perlengkapan aman.", 0, LocalTime.of(7, 0), LocalTime.of(7, 30), true),
                            new SeedItem(KategoriItem.PERSIAPAN, "Penyiapan pos kesehatan", "Lengkapi kotak P3K dan air minum.", 1, null, null, false),
                            new SeedItem(KategoriItem.RUNDOWN, "Apel pembukaan", "Pengarahan peserta dan panitia.", 0, LocalTime.of(8, 0), LocalTime.of(8, 20), false),
                            new SeedItem(KategoriItem.RUNDOWN, "Babak penyisihan", "Pertandingan awal cabang olahraga.", 0, LocalTime.of(8, 30), LocalTime.of(11, 0), false),
                            new SeedItem(KategoriItem.RUNDOWN, "Pengumuman pemenang", "Penyerahan penghargaan kepada pemenang.", null, LocalTime.of(15, 0), LocalTime.of(15, 30), false)
                    )
            )
    );

    private final IUserRepository userRepository;
    private final AcaraUseCase acaraUseCase;
    private final SeksiUseCase seksiUseCase;
    private final RundownUseCase rundownUseCase;
    private final Clock clock;
    private final String rootUsername;

    public DataSeeder(
            IUserRepository userRepository,
            AcaraUseCase acaraUseCase,
            SeksiUseCase seksiUseCase,
            RundownUseCase rundownUseCase,
            Clock clock,
            String rootUsername
    ) {
        this.userRepository = userRepository;
        this.acaraUseCase = acaraUseCase;
        this.seksiUseCase = seksiUseCase;
        this.rundownUseCase = rundownUseCase;
        this.clock = clock;
        this.rootUsername = rootUsername;
    }

    @Override
    public void run(ApplicationArguments args) throws DomainException {
        User admin = userRepository.findByUsername(rootUsername)
                .filter(User::isAdmin)
                .orElse(null);
        if (admin == null || !acaraUseCase.getAllAcara().isEmpty()) {
            return;
        }

        LocalDate today = LocalDate.now(clock);
        for (SampleEvent sample : SAMPLE_EVENTS) {
            Acara acara = acaraUseCase.addAcara(
                    admin.getId(),
                    sample.nama(),
                    today.plusDays(sample.daysFromToday()),
                    sample.lokasi(),
                    sample.deskripsi()
            );
            addSectionsAndItems(admin, acara, sample);
        }
    }

    private void addSectionsAndItems(User admin, Acara acara, SampleEvent sample) throws DomainException {
        List<Seksi> sections = new ArrayList<>();
        for (SeedSection section : sample.sections()) {
            sections.add(seksiUseCase.addSeksi(
                    admin.getId(), acara.getId(), section.nama(), section.chair(), section.description()
            ));
        }
        for (SeedItem item : sample.items()) {
            Integer seksiId = item.sectionIndex() == null ? null : sections.get(item.sectionIndex()).getId();
            RundownItem saved = rundownUseCase.addItem(
                    admin.getId(),
                    acara.getId(),
                    seksiId,
                    item.category(),
                    item.title(),
                    item.description(),
                    item.start(),
                    item.end()
            );
            if (item.finished()) {
                rundownUseCase.setSelesai(admin.getId(), saved.getId(), true);
            }
        }
    }

    private record SampleEvent(
            int daysFromToday,
            String nama,
            String lokasi,
            String deskripsi,
            List<SeedSection> sections,
            List<SeedItem> items
    ) {
    }

    private record SeedSection(String nama, String chair, String description) {
    }

    private record SeedItem(
            KategoriItem category,
            String title,
            String description,
            Integer sectionIndex,
            LocalTime start,
            LocalTime end,
            boolean finished
    ) {
    }
}
