import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { FarmInfo } from './models';

@Injectable({ providedIn: 'root' })
export class FarmService {
  private http = inject(HttpClient);
  info(): Observable<FarmInfo> {
    return this.http.get<FarmInfo>(`${environment.apiBaseUrl}/farm`);
  }
}
