#
# SPDX-FileCopyrightText: 2025 The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

$(call inherit-product, $(SRC_TARGET_DIR)/product/core_64_bit_only.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)

$(call inherit-product, device/nothing/asteroids/device.mk)
$(call inherit-product, vendor/lineage/config/common_full_phone.mk)

PRODUCT_BRAND := Nothing
PRODUCT_DEVICE := asteroids
PRODUCT_MANUFACTURER := Nothing
PRODUCT_MODEL := A059
PRODUCT_NAME := lineage_asteroids

PRODUCT_GMS_CLIENTID_BASE := android-nothing

PRODUCT_BUILD_PROP_OVERRIDES += \
    BuildDesc="Asteroids-user 16 BQ2A.250721.001-BP2A.250605.031.A3 2609281204 release-keys" \
    BuildFingerprint=Nothing/Asteroids/Asteroids:16/BQ2A.250721.001-BP2A.250605.031.A3/2609281204:user/release-keys \
    DeviceName=Asteroids \
    DeviceProduct=Asteroids \
    SystemDevice=Asteroids \
    SystemName=Asteroids

# Lunaris
PRODUCT_PRODUCT_PROPERTIES += \
    ro.lunaris.maintainer=fuzailmansuri

WITH_GMS := true
WITH_PIXEL_LAUNCHER := true
TARGET_USE_GPHOTOS := true
TARGET_USE_MAPS := true
TARGET_USE_FILES := true
TARGET_USE_GMAIL := true
TARGET_USE_WALLPAPERS := true

TARGET_BOOT_ANIMATION_RES := 1080
TARGET_CUSTOM_UDFPS := true
BYPASS_CHARGE_SUPPORTED := true
TARGET_ENABLE_BLUR := true
TARGET_SUPPORTS_QUICK_TAP := true
USE_REALITY_ENGINE := true
SURFACE_FLINGER_BOOST := true

$(call soong_config_set,surfaceflinger,frame_rate_category_high,120)
$(call soong_config_set,surfaceflinger,frame_rate_category_min,60)
