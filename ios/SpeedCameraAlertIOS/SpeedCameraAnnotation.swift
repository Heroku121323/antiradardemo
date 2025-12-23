import Foundation
import CoreLocation

struct SpeedCameraAnnotation: Identifiable {
    let id: Int64
    let latitude: Double
    let longitude: Double
    let speedLimit: Int?
    
    var coordinate: CLLocationCoordinate2D {
        CLLocationCoordinate2D(latitude: latitude, longitude: longitude)
    }
}



