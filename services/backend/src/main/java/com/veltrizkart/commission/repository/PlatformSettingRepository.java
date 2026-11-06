package com.veltrizkart.commission.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.veltrizkart.commission.entity.PlatformSetting;
public interface PlatformSettingRepository extends JpaRepository<PlatformSetting, Long> { Optional<PlatformSetting> findFirstByOrderByIdAsc(); }
