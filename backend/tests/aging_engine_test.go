package tests

import (
	"testing"
	"time"

	"github.com/worship/nityamandir/backend/internal/service"
)

func TestCalculateAging(t *testing.T) {
	now := time.Now().UTC()

	tests := []struct {
		name              string
		worshipOffset     time.Duration
		cleanOffset       time.Duration
		expectNeedsClean  bool
		minDust           float64
		maxDust           float64
		minWither         float64
		maxWither         float64
	}{
		{
			name:             "Pristine (2 hours after worship)",
			worshipOffset:    -2 * time.Hour,
			cleanOffset:      -2 * time.Hour,
			expectNeedsClean: false,
			minDust:          0.0,
			maxDust:          0.0,
			minWither:        0.0,
			maxWither:        0.0,
		},
		{
			name:             "Wither threshold (6 hours after worship)",
			worshipOffset:    -6 * time.Hour,
			cleanOffset:      -6 * time.Hour,
			expectNeedsClean: true,
			minDust:          0.0,
			maxDust:          0.0,
			minWither:        0.55,
			maxWither:        0.60,
		},
		{
			name:             "Next Morning (18 hours after worship - no dirt accumulation)",
			worshipOffset:    -18 * time.Hour,
			cleanOffset:      -18 * time.Hour,
			expectNeedsClean: true,
			minDust:          0.0,
			maxDust:          0.0,
			minWither:        0.70,
			maxWither:        0.85,
		},
		{
			name:             "Multiple Days (48 hours after worship - no dirt accumulation)",
			worshipOffset:    -48 * time.Hour,
			cleanOffset:      -48 * time.Hour,
			expectNeedsClean: true,
			minDust:          0.0,
			maxDust:          0.0,
			minWither:        0.90,
			maxWither:        1.0,
		},
		{
			name:             "Week Elapsed (168 hours after worship - zero dirt)",
			worshipOffset:    -168 * time.Hour,
			cleanOffset:      -168 * time.Hour,
			expectNeedsClean: true,
			minDust:          0.0,
			maxDust:          0.0,
			minWither:        0.99,
			maxWither:        1.0,
		},
	}

	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			worshipTime := now.Add(tc.worshipOffset)
			cleanTime := now.Add(tc.cleanOffset)

			metrics := service.CalculateAging(&worshipTime, &cleanTime, now)

			if metrics.NeedsCleaning != tc.expectNeedsClean {
				t.Errorf("expected NeedsCleaning=%v, got %v", tc.expectNeedsClean, metrics.NeedsCleaning)
			}
			if metrics.DustLevel < tc.minDust || metrics.DustLevel > tc.maxDust {
				t.Errorf("dust level %v outside range [%v, %v]", metrics.DustLevel, tc.minDust, tc.maxDust)
			}
			if metrics.FlowerWitherFactor < tc.minWither || metrics.FlowerWitherFactor > tc.maxWither {
				t.Errorf("flower wither %v outside range [%v, %v]", metrics.FlowerWitherFactor, tc.minWither, tc.maxWither)
			}
		})
	}
}
