package com.akif.lightlife.security;

import com.akif.lightlife.entity.Diyetisyen;
import com.akif.lightlife.entity.Kullanici;
import com.akif.lightlife.repository.DiyetisyenRepository;
import com.akif.lightlife.repository.KullaniciRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final KullaniciRepository kullaniciRepository;
    private final DiyetisyenRepository diyetisyenRepository; // Diyetisyen reposu eklendi

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        
        // 1. ADIM: Önce Kullanıcılar tablosunda arıyoruz
        Optional<Kullanici> kullaniciOpt = kullaniciRepository.findByEmail(email);
        if (kullaniciOpt.isPresent()) {
            Kullanici k = kullaniciOpt.get();
            // Kullanıcının rolünü belirliyoruz. Eğer veritabanında rol null ise varsayılan olarak "USER" atıyoruz.
            String rol = k.getRol() != null ? k.getRol() : "USER";
            List<SimpleGrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + rol));
            
            return new User(
                    k.getEmail(),
                    k.getSifre(),
                    authorities
            );
        }

        // 2. ADIM: Kullanıcılar tablosunda yoksa, Diyetisyenler tablosunda arıyoruz
        Optional<Diyetisyen> diyetisyenOpt = diyetisyenRepository.findByEmail(email);
        if (diyetisyenOpt.isPresent()) {
            Diyetisyen d = diyetisyenOpt.get();
            // Diyetisyen tablosunda özel bir rol alanı varsa o alınabilir, yoksa varsayılan olarak DIYETISYEN rolü veriyoruz.
            List<SimpleGrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_DIYETISYEN"));
            
            return new User(
                    d.getEmail(),
                    d.getSifre(),
                    authorities
            );
        }

        // 3. ADIM: İki tabloda da kayıt bulunamadıysa hata fırlatıyoruz
        throw new UsernameNotFoundException("Kullanıcı veya Diyetisyen bulunamadı: " + email);
    }
}