package service

import (
	"math"
	"time"

	"github.com/worship/nityamandir/backend/internal/model"
)

// CalculateAging computes flower withering after 6 hours without daily dirt accumulation.
func CalculateAging(lastWorshipTime, lastCleanedTime *time.Time, currentTime time.Time) model.AgingMetrics {
	var reference *time.Time
	switch {
	case lastWorshipTime != nil && lastCleanedTime != nil:
		if lastCleanedTime.After(*lastWorshipTime) {
			reference = lastCleanedTime
		} else {
			reference = lastWorshipTime
		}
	case lastWorshipTime != nil:
		reference = lastWorshipTime
	case lastCleanedTime != nil:
		reference = lastCleanedTime
	}

	if reference == nil {
		// New temple setup: pristine, ready for first worship
		return model.AgingMetrics{
			ElapsedHours:       0.0,
			DustLevel:          0.0,
			FlowerWitherFactor: 0.0,
			NeedsCleaning:      false,
			StatusDescription:  "मंदिर नवनिर्मित एवं पवित्र है। प्रथम पूजा आरंभ करें।",
		}
	}

	elapsed := currentTime.Sub(*reference)
	if elapsed < 0 {
		elapsed = 0
	}
	elapsedHours := elapsed.Hours()

	// Daily dirt accumulation has been removed; only offered flowers wither after 6 hours.
	const witherHours = 6.0
	var flowerWither float64
	if elapsedHours >= witherHours {
		hoursPastWither := elapsedHours - witherHours
		flowerWither = 0.55 + 0.45*(1.0-math.Exp(-hoursPastWither/18.0))
	}

	needsCleaning := elapsedHours >= witherHours

	var status string
	if !needsCleaning {
		status = "मंदिर प्रकाशमान एवं पावन है। (Temple is fresh and sacred.)"
	} else {
		status = "चढ़ाए हुए फूल मुरझा गए हैं। पूजा से पहले उन्हें हटाएँ। (Offered flowers have withered. Clear them before worship.)"
	}

	return model.AgingMetrics{
		ElapsedHours:       math.Round(elapsedHours*100) / 100,
		DustLevel:          0.0,
		FlowerWitherFactor: math.Round(flowerWither*1000) / 1000,
		NeedsCleaning:      needsCleaning,
		StatusDescription:  status,
	}
}
