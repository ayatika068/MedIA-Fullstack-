import urllib.request
import json
import time

url = 'http://localhost:8082/api/rendezvous/ajouter'
headers = {'Content-Type': 'application/json'}
data = [
    {'nomPatient': 'Almas Tika', 'type': 'Consultation cardiologique', 'statut': 'MAINT.', 'heure': '09:30'},
    {'nomPatient': 'Mohammed Tika', 'type': 'Bilan diabetologique', 'statut': 'AUJOURD\'HUI', 'heure': '11:00'},
    {'nomPatient': 'Habiba Assale', 'type': 'Resultats IRM', 'statut': 'AUJOURD\'HUI', 'heure': '14:15'},
    {'nomPatient': 'Test TC', 'type': 'Suivi teleconsultation', 'statut': 'AUJOURD\'HUI', 'heure': '16:00'}
]

for d in data:
    req = urllib.request.Request(url, data=json.dumps(d).encode('utf-8'), headers=headers)
    try:
        urllib.request.urlopen(req)
        print('Added', d['nomPatient'])
    except Exception as e:
        print('Error adding', d['nomPatient'], e)
