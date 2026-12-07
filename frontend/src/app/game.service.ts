import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class GameService {

  private apiUrl = 'http://localhost:8081/api/rooms';

  constructor(private http: HttpClient) {}

  createRoom(hostName: string): Observable<any> {
    return this.http.post(`${this.apiUrl}/create`, {
      hostName: hostName
    });
  }
}