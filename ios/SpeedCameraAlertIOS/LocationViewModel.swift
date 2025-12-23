import Foundation
import CoreLocation
import MapKit

final class LocationViewModel: NSObject, ObservableObject, CLLocationManagerDelegate {
    @Published var region = MKCoordinateRegion(
        center: CLLocationCoordinate2D(latitude: 55.7558, longitude: 37.6173),
        span: MKCoordinateSpan(latitudeDelta: 0.2, longitudeDelta: 0.2)
    )
    
    @Published var currentSpeedKmh: Double = 0
    @Published var currentSpeedLimit: Int? = nil
    @Published var cameras: [SpeedCameraAnnotation] = []
    
    private let locationManager = CLLocationManager()
    
    var currentSpeedLimitText: String {
        if let limit = currentSpeedLimit {
            return "\(limit) км/ч"
        }
        return "не определено"
    }
    
    override init() {
        super.init()
        locationManager.delegate = self
        locationManager.desiredAccuracy = kCLLocationAccuracyBest
        locationManager.activityType = .automotiveNavigation
        locationManager.distanceFilter = 5
    }
    
    func requestLocation() {
        locationManager.requestWhenInUseAuthorization()
        locationManager.startUpdatingLocation()
        locationManager.startUpdatingHeading()
    }
    
    func loadMockCameras() {
        // Заглушка: несколько камер в Москве для отрисовки на карте
        cameras = [
            SpeedCameraAnnotation(
                id: 1,
                latitude: 55.7577,
                longitude: 37.6150,
                speedLimit: 60
            ),
            SpeedCameraAnnotation(
                id: 2,
                latitude: 55.7600,
                longitude: 37.6200,
                speedLimit: 40
            ),
            SpeedCameraAnnotation(
                id: 3,
                latitude: 55.7500,
                longitude: 37.6100,
                speedLimit: 80
            )
        ]
    }
    
    // MARK: - CLLocationManagerDelegate
    
    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let location = locations.last else { return }
        
        DispatchQueue.main.async {
            self.region.center = location.coordinate
            
            let speed = max(location.speed, 0) // м/с
            self.currentSpeedKmh = speed * 3.6
            
            // Простейшая логика поиска ближайшей камеры в радиусе 500 м
            let nearest = self.cameras
                .map { camera -> (SpeedCameraAnnotation, CLLocationDistance) in
                    let camLocation = CLLocation(latitude: camera.latitude, longitude: camera.longitude)
                    return (camera, camLocation.distance(from: location))
                }
                .filter { $0.1 <= 500 }
                .min(by: { $0.1 < $1.1 })
            
            self.currentSpeedLimit = nearest?.0.speedLimit
        }
    }
    
    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        print("Location error: \(error.localizedDescription)")
    }
}



