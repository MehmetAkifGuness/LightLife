package com.akif.lightlife.controller;

import com.akif.lightlife.dto.request.KullaniciGirisRequest;
import com.akif.lightlife.dto.request.KullaniciKayitRequest;
import com.akif.lightlife.dto.request.KullaniciProfilGuncelleRequest;
import com.akif.lightlife.dto.response.DiyetisyenResponse;
import com.akif.lightlife.dto.response.KullaniciResponse;
import com.akif.lightlife.exception.BadRequestException;
import com.akif.lightlife.service.KullaniciService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/kullanicilar")
@RequiredArgsConstructor
public class KullaniciController {

    private final KullaniciService kullaniciService;
    private final AuthenticationManager authenticationManager;

    @PostMapping("/kayit")
    public ResponseEntity<KullaniciResponse> kayit(@Valid @RequestBody KullaniciKayitRequest request) {
        return ResponseEntity.ok(kullaniciService.kayit(request));
    }

    @PostMapping("/giris")
    public ResponseEntity<KullaniciResponse> giris(
            @Valid @RequestBody KullaniciGirisRequest request,
            HttpServletRequest httpRequest) {
        
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getSifre())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, SecurityContextHolder.getContext());

        return ResponseEntity.ok(kullaniciService.giris(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<KullaniciResponse> getById(@PathVariable Long id) {
        // GET işlemi genellikle hassastır. Sadece kendi profilini görebilmeli.
        guvenlikKontrolu(id);
        return ResponseEntity.ok(kullaniciService.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<KullaniciResponse> profilGuncelle(
            @PathVariable Long id, 
            @Valid @RequestBody KullaniciProfilGuncelleRequest request) {
        guvenlikKontrolu(id); // IDOR Koruması
        return ResponseEntity.ok(kullaniciService.profilGuncelle(id, request));
    }

    @PutMapping("/{id}/sifre")
    public ResponseEntity<Void> sifreGuncelle(
            @PathVariable Long id, 
            @RequestBody SifreGuncelleRequest req) {
        guvenlikKontrolu(id); // IDOR Koruması
        if (req.eskiSifre() == null || req.yeniSifre() == null) {
            throw new BadRequestException("Eski ve yeni şifre zorunludur");
        }
        kullaniciService.sifreGuncelle(id, req.eskiSifre(), req.yeniSifre());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/diyetisyen-ata")
    public ResponseEntity<Void> diyetisyenAta(
            @PathVariable Long id, 
            @RequestBody DiyetisyenAtaRequest req) {
        guvenlikKontrolu(id); // IDOR Koruması
        if (req.diyetisyenId() == null) {
            throw new BadRequestException("diyetisyenId zorunludur");
        }
        kullaniciService.diyetisyenAta(id, req.diyetisyenId());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/diyetisyenler")
    public ResponseEntity<List<DiyetisyenResponse>> getKullanicininDiyetisyeni(@PathVariable Long id) {
        guvenlikKontrolu(id); // IDOR Koruması
        KullaniciResponse k = kullaniciService.getById(id);
        if (k.getDiyetisyen() == null && k.getDiyetisyenId() == null) {
            return ResponseEntity.ok(List.of());
        }
        
        DiyetisyenResponse d = k.getDiyetisyen() != null ? k.getDiyetisyen() :
                DiyetisyenResponse.builder()
                    .id(k.getDiyetisyenId())
                    .ad(k.getDiyetisyenAd())
                    .soyad(k.getDiyetisyenSoyad())
                    .build();
        return ResponseEntity.ok(List.of(d));
    }

    // --- GÜVENLİK YARDIMCI METODU ---
    private void guvenlikKontrolu(Long requestEdenId) {
        // Oturumu açık olan kullanıcının emailini alıyoruz
        String girisYapanKullaniciEmaili = SecurityContextHolder.getContext().getAuthentication().getName();
        
        // İşlem yapılmak istenen hedefin bilgilerini alıyoruz
        KullaniciResponse islemYapilacakKullanici = kullaniciService.getById(requestEdenId);
        
        // Eğer giren kişi ile işlem yapılmak istenen kişi aynı değilse erişimi engelliyoruz (Admin rolünüz varsa buraya eklenebilir)
        if (!islemYapilacakKullanici.getEmail().equals(girisYapanKullaniciEmaili)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Yetkisiz işlem: Başka bir kullanıcının verisine erişemezsiniz!");
        }
    }

    public record SifreGuncelleRequest(String eskiSifre, String yeniSifre) {}
    public record DiyetisyenAtaRequest(Long diyetisyenId) {}
}