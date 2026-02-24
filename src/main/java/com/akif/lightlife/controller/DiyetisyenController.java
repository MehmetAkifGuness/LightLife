package com.akif.lightlife.controller;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import com.akif.lightlife.dto.request.DiyetisyenGirisRequest;
import com.akif.lightlife.dto.request.DiyetisyenKayitRequest;
import com.akif.lightlife.dto.request.DiyetisyenProfilGuncelleRequest;
import com.akif.lightlife.dto.request.SifreGuncelleRequest; 
import com.akif.lightlife.dto.response.DiyetisyenResponse;
import com.akif.lightlife.dto.response.KullaniciResponse;
import com.akif.lightlife.service.DiyetisyenService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/diyetisyen")
@RequiredArgsConstructor
public class DiyetisyenController {

    private final DiyetisyenService service;
    private final AuthenticationManager authenticationManager; // Güvenlik için eklendi

    // ====================== AUTH ======================

    @PostMapping("/kayit")
    public ResponseEntity<DiyetisyenResponse> kayit(@RequestBody DiyetisyenKayitRequest r) {
        return ResponseEntity.ok(service.kayit(r));
    }

    @PostMapping("/giris")
    public ResponseEntity<DiyetisyenResponse> login(
            @RequestBody DiyetisyenGirisRequest r,
            HttpServletRequest httpRequest) { // Session oluşturmak için eklendi
        
        // 1. Spring Security ile kimlik doğrulaması yap
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(r.getEmail(), r.getSifre())
        );

        // 2. Doğrulama başarılıysa, Security Context oluştur
        SecurityContextHolder.getContext().setAuthentication(authentication);

        // 3. Oturumu (Session) oluştur ve Context'i içine kaydet
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, SecurityContextHolder.getContext());

        return ResponseEntity.ok(service.giris(r));
    }

    // ====================== CRUD ======================

    @GetMapping("/{id}")
    public ResponseEntity<DiyetisyenResponse> getById(@PathVariable Long id) {
        guvenlikKontrolu(id); // IDOR Koruması
        return ResponseEntity.ok(service.getById(id));
    }

    @GetMapping
    public ResponseEntity<List<DiyetisyenResponse>> getAll() {
        // Bu endpointi sadece sistem yöneticileri görebilmelidir, 
        // şimdilik açık bırakıyoruz ancak canlı ortamda admin yetkisi gerektirmesi tavsiye edilir.
        return ResponseEntity.ok(service.getAll());
    }

    // ====================== PROFİL GÜNCELLE ======================

    @PutMapping("/{id}")
    public ResponseEntity<DiyetisyenResponse> profilGuncelle(
            @PathVariable Long id,
            @RequestBody DiyetisyenProfilGuncelleRequest request
    ) {
        guvenlikKontrolu(id); // IDOR Koruması
        return ResponseEntity.ok(service.profilGuncelle(id, request));
    }

    // ====================== DİYETİSYENİN DANIŞANLARI ======================

    @GetMapping("/{id}/kullanicilar")
    public ResponseEntity<List<KullaniciResponse>> getKullanicilar(@PathVariable Long id) {
        guvenlikKontrolu(id); // IDOR Koruması
        return ResponseEntity.ok(service.getKullanicilar(id));
    }

    // ====================== ŞİFRE GÜNCELLE ======================

    @PutMapping("/{id}/sifre")
    public ResponseEntity<String> sifreDegistir(
            @PathVariable Long id,
            @RequestBody SifreGuncelleRequest request
    ) {
        guvenlikKontrolu(id); // IDOR Koruması
        service.sifreDegistir(id, request.getEskiSifre(), request.getYeniSifre());
        return ResponseEntity.ok("Şifre başarıyla güncellendi birtanem.");
    }

    // --- GÜVENLİK YARDIMCI METODU ---
    private void guvenlikKontrolu(Long requestEdenId) {
        // Oturumu açık olan kullanıcının emailini alıyoruz
        String girisYapanKullaniciEmaili = SecurityContextHolder.getContext().getAuthentication().getName();
        
        // İşlem yapılmak istenen hedefin bilgilerini alıyoruz
        DiyetisyenResponse islemYapilacakDiyetisyen = service.getById(requestEdenId);
        
        // Eğer giren kişi ile işlem yapılmak istenen kişi aynı değilse erişimi engelliyoruz
        if (!islemYapilacakDiyetisyen.getEmail().equals(girisYapanKullaniciEmaili)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Yetkisiz işlem: Başka bir diyetisyenin verisine erişemezsiniz!");
        }
    }
}