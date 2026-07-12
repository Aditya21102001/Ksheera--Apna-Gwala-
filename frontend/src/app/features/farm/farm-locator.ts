import {
  Component, ChangeDetectionStrategy, inject, signal,
  afterNextRender, OnDestroy, ElementRef, viewChild,
} from '@angular/core';
import * as L from 'leaflet';
import { firstValueFrom } from 'rxjs';
import { FarmService } from '../../core/farm.service';
import { FarmInfo } from '../../core/models';

@Component({
  selector: 'app-farm-locator',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="container">
      <h2>Locate our farm 🐄</h2>
      @if (farm(); as f) {
        <div class="card row">
          <div>
            <strong>{{ f.name }}</strong>
            <div class="muted">{{ f.address }}</div>
            @if (distanceKm() !== null) {
              <div class="pill">~{{ distanceKm() }} km from you</div>
            }
          </div>
          <span class="spacer"></span>
          <button class="ghost" (click)="locateMe()">📍 Show my location</button>
        </div>
      }
      <div class="card" style="padding:0; overflow:hidden; margin-top:1rem">
        <div #map class="map"></div>
      </div>
    </div>
  `,
  styles: [`.map { height: 420px; width: 100%; }`],
})
export class FarmLocator implements OnDestroy {
  private farmSvc = inject(FarmService);
  farm = signal<FarmInfo | null>(null);
  distanceKm = signal<number | null>(null);

  private mapEl = viewChild<ElementRef<HTMLDivElement>>('map');
  private map?: L.Map;
  private meMarker?: L.CircleMarker;

  constructor() {
    afterNextRender(() => this.setup());
  }

  private async setup(): Promise<void> {
    const info = await firstValueFrom(this.farmSvc.info());
    this.farm.set(info);
    const el = this.mapEl()?.nativeElement;
    if (!el) return;
    this.map = L.map(el).setView([info.latitude, info.longitude], 13);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '© OpenStreetMap', maxZoom: 19,
    }).addTo(this.map);
    L.circleMarker([info.latitude, info.longitude], {
      radius: 12, color: '#2e7d32', fillColor: '#2e7d32', fillOpacity: 0.9,
    }).addTo(this.map).bindPopup(`🐄 ${info.name}`).openPopup();
  }

  locateMe(): void {
    navigator.geolocation?.getCurrentPosition((pos) => {
      const { latitude, longitude } = pos.coords;
      const f = this.farm();
      if (!this.map || !f) return;
      if (!this.meMarker) {
        this.meMarker = L.circleMarker([latitude, longitude], {
          radius: 9, color: '#1565c0', fillColor: '#1565c0', fillOpacity: 0.9,
        }).addTo(this.map).bindPopup('📍 You are here');
      } else {
        this.meMarker.setLatLng([latitude, longitude]);
      }
      this.map.fitBounds(L.latLngBounds(
        [f.latitude, f.longitude], [latitude, longitude],
      ).pad(0.3));
      this.distanceKm.set(this.haversine(f.latitude, f.longitude, latitude, longitude));
    });
  }

  private haversine(lat1: number, lon1: number, lat2: number, lon2: number): number {
    const R = 6371;
    const dLat = ((lat2 - lat1) * Math.PI) / 180;
    const dLon = ((lon2 - lon1) * Math.PI) / 180;
    const a = Math.sin(dLat / 2) ** 2 +
      Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLon / 2) ** 2;
    return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10) / 10;
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }
}
