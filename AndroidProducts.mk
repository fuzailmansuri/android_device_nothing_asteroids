#
# SPDX-FileCopyrightText: 2025 The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
#

PRODUCT_MAKEFILES := \
    $(LOCAL_DIR)/lineage_asteroids.mk \
    $(LOCAL_DIR)/custom_asteroids.mk

COMMON_LUNCH_CHOICES := \
    custom_asteroids-userdebug \
    custom_asteroids-user \
    custom_asteroids-eng
